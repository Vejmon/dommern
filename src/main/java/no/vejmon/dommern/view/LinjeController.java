package no.vejmon.dommern.view;


import no.vejmon.dommern.bane.BaneType;
import no.vejmon.dommern.bane.kusk.Kusk;
import no.vejmon.dommern.bane.runde.MinimalRunde;
import no.vejmon.dommern.judge.LinjeDommer;
import no.vejmon.dommern.judge.NyRundeEvent;
import no.vejmon.dommern.judge.OnKuskerChangedEvent;
import no.vejmon.dommern.lyttere.PicoFlashEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/linje")
public class LinjeController {

    private final LinjeDommer linjeDommer;
    private static SseEmitter emitter;
    private final ApplicationEventPublisher publisher;
    private final List<BaneType> baneList;
    private UUID currentFlash;


    public LinjeController(LinjeDommer linjeDommer, ApplicationEventPublisher publisher, List<BaneType> baneList) {
        this.linjeDommer = linjeDommer;
        this.publisher = publisher;
        this.baneList = baneList;
        registerEmitter();
    }


    @GetMapping
    public List<Kusk> getActiveKusker() {
        return linjeDommer.getKusker();
    }

    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public synchronized SseEmitter streamKusks() throws IOException {
        registerEmitter();
        emitToCurrent();
        return emitter;
    }

    public synchronized void emitToCurrent() throws IOException {
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event().data(linjeDommer.getKuskerAsDto()));
        } catch (AsyncRequestNotUsableException e) {
            emitter = null;
        }
    }

    public synchronized void emitToCurrent(List<Kusk> kusker) throws IOException {
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event().data(kusker));
        } catch (AsyncRequestNotUsableException e) {
            emitter = null;
        }
    }

    private synchronized void registerEmitter() {
        if (emitter != null) {
            emitter.complete();
        }
        emitter = new SseEmitter(Long.MAX_VALUE);
        emitter.onError(e -> emitter = null);
        emitter.onTimeout(() -> emitter = null);
    }

    @GetMapping("/bane/{bane}")
    public @ResponseBody void registerLap(@PathVariable Integer bane) {
        for (BaneType baneType: baneList){
            if (baneType.getGpioPin().equals(bane)) {
                publisher.publishEvent(new NyRundeEvent(this, new MinimalRunde(baneType, System.nanoTime() / 1000), this.currentFlash));
            }
        }
    }

    @EventListener
    @Async
    public void handleKuskerChangedEvent(OnKuskerChangedEvent event) throws IOException {
        emitToCurrent(event.getKusker());
    }

    @EventListener
    @Async
    public void newFlash(PicoFlashEvent event) {
        this.currentFlash = event.getCurrentFlash();
    }


}
