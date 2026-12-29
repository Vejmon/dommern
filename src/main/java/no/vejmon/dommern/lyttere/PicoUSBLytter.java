package no.vejmon.dommern.lyttere;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.fazecast.jSerialComm.SerialPortMessageListener;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import no.vejmon.dommern.bane.BaneType;
import no.vejmon.dommern.bane.runde.MinimalRunde;
import no.vejmon.dommern.judge.NyRundeEvent;
import no.vejmon.dommern.pico.PicoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

@Component
@Slf4j
@Profile({"local", "pico"}) // used when run on a computer in conjunction with a raspberry pico board
@Getter
public class PicoUSBLytter implements Lytter {

    private final PicoService picoService;
    private final List<BaneType> baneList;
    private final ApplicationEventPublisher publisher;
    @Value("${pico.uf2location:}")
    private String uf2Location;
    private CountDownLatch stopLatch;
    private UUID currentFlash;


    public PicoUSBLytter(PicoService picoService, List<BaneType> baneList, ApplicationEventPublisher publisher) {
        this.picoService = picoService;
        this.baneList = baneList;
        this.publisher = publisher;
        this.currentFlash = UUID.randomUUID();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init(){
        try {
            log.info("Attempting to restart pico");
            if (uf2Location.isBlank())
                picoService.restart();
            else
                picoService.flash();

            log.info("Attaching listener");
        } catch (Exception e){
            log.error(e.getMessage());
            if (!Objects.equals(System.getenv("SPRING_PROFILES_ACTIVE"), "local"))
                System.exit(1);

            log.info("Failed to attach listener, faking a flash");
            publishNewFlash();
        }
    }


    public void listen() {
        publishNewFlash();
        this.stopLatch = new CountDownLatch(1);
        SerialPort port = picoService.findPicoPort();
        port.setBaudRate(115200);
        port.setNumDataBits(8);
        port.setNumStopBits(SerialPort.ONE_STOP_BIT);
        port.setParity(SerialPort.NO_PARITY);
        port.openPort();

        // byte[] delimiter = { (byte) 0x0D, (byte) 0x0A }; // e.g. CRLF
        byte[] delimiter = { '\r', '\n' };
        boolean delimiterIsEnd = true;
        port.addDataListener(new SerialPortMessageListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
            }

            @Override
            public byte[] getMessageDelimiter() {
                return delimiter;
            }

            @Override
            public boolean delimiterIndicatesEndOfMessage() {
                return delimiterIsEnd;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                if (event.getEventType() == SerialPort.LISTENING_EVENT_DATA_RECEIVED) {
                    String[] message = new String(event.getReceivedData()).split(":");
                    Integer pin = Integer.parseInt(message[0]);
                    Long time = Long.parseLong(message[1].stripTrailing());
                    for (BaneType banetype: baneList){
                        if (Objects.equals(banetype.getGpioPin(), pin)){
                            MinimalRunde runde = new MinimalRunde(banetype, time);
                            publisher.publishEvent(new NyRundeEvent(this, runde, currentFlash));
                        }
                    }
                }
            }
        });

        try { stopLatch.await(); } catch (InterruptedException ignored) {}

        log.info("Shutting down picolistener");
        port.removeDataListener();
        port.closePort();

    }

    @EventListener
    public void picoUSBEvents(PicoUSBEvent event) {
        if (event.getType() == PicoUSBEvent.PicoUSBEventType.STOP)
            stop();
        else if (event.getType() == PicoUSBEvent.PicoUSBEventType.LISTEN)
            listen();
    }

    private void publishNewFlash(){
        this.currentFlash = UUID.randomUUID();
        publisher.publishEvent(new PicoFlashEvent(this, currentFlash));
    }

    @PreDestroy
    public void stop() {
        stopLatch.countDown();
    }


}
