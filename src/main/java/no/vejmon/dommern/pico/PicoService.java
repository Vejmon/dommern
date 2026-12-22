package no.vejmon.dommern.pico;

import com.fazecast.jSerialComm.SerialPort;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import no.vejmon.dommern.lyttere.PicoUSBEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class PicoService {

    @Value("${pico.picotool:}")
    private String picotoolBin;
    @Value("${pico.uf2location:}")
    private String uf2Location;
    private List<String> flashCommand;
    private List<String> picotoolForce;
    private final ApplicationEventPublisher publisher;

    public PicoService(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }


    @PostConstruct
    public void init() {
        flashCommand = new ArrayList<>(List.of(picotoolBin, "load", "-x", uf2Location));
        picotoolForce = new ArrayList<>(List.of(picotoolBin, "reboot", "-f"));
    }

    public void restart() throws IOException, InterruptedException {
        try {
            stop();
        } catch (Exception e) {
            log.info("stop failed during restart");
        }
        TimeUnit.SECONDS.sleep(2);
        start();
        TimeUnit.SECONDS.sleep(2);
    }

    public void start() throws IOException, InterruptedException {
        // setClock(); TODO: attempt to implement sollution with only machine clock from pico2
        ArrayList<String> command = new ArrayList<>(picotoolForce);
        command.addLast("-a"); // a for application mode
        Process p = new ProcessBuilder(command)
                .inheritIO()
                .start();

        int exit = p.waitFor();
        if (exit != 0) {
            throw new IOException("picotool stop failed: " + exit);
        }
    }

    public void stop() throws IOException, InterruptedException {
        ArrayList<String> command = new ArrayList<>(picotoolForce);
        command.addLast("-u"); // u for USB to BOOTSEL mode
        Process p = new ProcessBuilder(command)
                .inheritIO()
                .start();
        int exit = p.waitFor();
        if (exit != 0) {
            throw new IOException("picotool stop failed: " + exit);
        }
    }

    public void flash() throws IOException, InterruptedException {
        try {
            stop();
        } catch (Exception e) {
            log.info("stop failed during flash");
        }
        TimeUnit.SECONDS.sleep(2);
        Process p = new ProcessBuilder(flashCommand)
                .inheritIO()
                .start();
        int exit = p.waitFor();
        if (exit != 0) {
            throw new IOException("picotool stop failed: " + exit);
        }
        TimeUnit.SECONDS.sleep(2);
    }

    public void restartListener() throws IOException, InterruptedException {
        publisher.publishEvent(new PicoUSBEvent(PicoUSBEvent.PicoUSBEventType.STOP));
        TimeUnit.SECONDS.sleep(2);
        flash();
        TimeUnit.SECONDS.sleep(2);
        publisher.publishEvent(new PicoUSBEvent(PicoUSBEvent.PicoUSBEventType.LISTEN));
    }

    public void setClock() throws IOException, InterruptedException {
        long epoch = System.currentTimeMillis();
        ArrayList<String> picotoolSetClock = new ArrayList<>(List.of(
                picotoolBin, "config", "-s", "current_epoch_millis" , "%d".formatted(epoch)));

        Process p = new ProcessBuilder(picotoolSetClock)
                .inheritIO()
                .start();

        int exit = p.waitFor();
        if (exit != 0) {
                throw new IOException("picotool stop failed: " + exit);
        }
    }

    public SerialPort findPicoPort() {
        SerialPort[] ports = SerialPort.getCommPorts();
        try {
            int retries = 5;
            while (ports.length == 0 && retries-- > 0) {
                Thread.sleep(500); // give the OS time to register the port
                ports = SerialPort.getCommPorts();
            }
            for (SerialPort port : ports) {
                if ("pico".equalsIgnoreCase(port.getDescriptivePortName())) {
                    log.info("Found Pico: systemName: {}, descriptivePortName: {}", port.getSystemPortName(), port.getDescriptivePortName());
                    return port;
                }
            }
        }
        catch (InterruptedException e){
            throw new RuntimeException("No Pico found. len ports = %s".formatted(ports.length));
        }
        throw new RuntimeException("No Pico found, list of ports empty.");
    }

}
