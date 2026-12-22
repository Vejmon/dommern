package no.vejmon.dommern.judge;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class RefreshKusks extends ApplicationEvent {

    public RefreshKusks(Object source) {
        super(source);
    }

}
