package no.vejmon.dommern.judge;

import lombok.Getter;
import no.vejmon.dommern.bane.runde.MinimalRunde;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

@Getter
public class NyRundeEvent extends ApplicationEvent {

    private final MinimalRunde runde;
    private UUID currentFlash = null;

    public NyRundeEvent(Object source, MinimalRunde runde, UUID currentFlash) {
        super(source);
        this.runde = runde;
        this.currentFlash = currentFlash;
    }
    public NyRundeEvent(Object source, MinimalRunde runde) {
        super(source);
        this.runde = runde;
    }

}
