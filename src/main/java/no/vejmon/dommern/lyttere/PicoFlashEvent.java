package no.vejmon.dommern.lyttere;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;
@Getter
public class PicoFlashEvent extends ApplicationEvent {
    private final UUID currentFlash;

    public PicoFlashEvent(Object source, UUID currentFlash) {
        super(source);
        this.currentFlash = currentFlash;
    }

}
