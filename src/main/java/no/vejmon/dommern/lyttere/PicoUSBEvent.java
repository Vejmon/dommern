package no.vejmon.dommern.lyttere;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class PicoUSBEvent extends ApplicationEvent {

    private final PicoUSBEventType type;

    public PicoUSBEvent(PicoUSBEventType type) {
        super(type);
        this.type = type;
    }

    public enum PicoUSBEventType {
        STOP,
        LISTEN
    }

}

