package no.vejmon.dommern.judge;

import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import no.vejmon.dommern.bane.BaneType;
import no.vejmon.dommern.bane.kusk.Kusk;
import no.vejmon.dommern.bane.kusk.KuskService;
import no.vejmon.dommern.bane.laup.Laup;
import no.vejmon.dommern.bane.runde.MinimalRunde;
import no.vejmon.dommern.bane.runde.Runde;
import no.vejmon.dommern.bane.runde.RundeRepository;
import no.vejmon.dommern.lyttere.Lyd;
import no.vejmon.dommern.lyttere.LydType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@Service
public class LinjeDommer {

    private final List<Kusk> kusker = new ArrayList<>();
    @Getter(AccessLevel.NONE)
    private final KuskService kuskService;
    @Getter(AccessLevel.NONE)
    private final ApplicationEventPublisher publisher;
    private final TransactionTemplate txTemplate;


    private Laup laup = null;
    private final RundeRepository rundeRepository;

    public LinjeDommer(KuskService kuskService,
                       ApplicationEventPublisher publisher,
                       TransactionTemplate txTemplate,
                       RundeRepository rundeRepository) {
        this.kuskService = kuskService;
        this.publisher = publisher;
        this.txTemplate = txTemplate;
        this.rundeRepository = rundeRepository;
    }

    @PostConstruct
    public void init() {
        kuskService.placeAllKusksInDepo();
        kusker.add(kuskService.initKusk(BaneType.KORTESTE_VEIEN));
        kusker.add(kuskService.initKusk(BaneType.FRODE_SPESIAL));
        kusker.add(kuskService.initKusk(BaneType.UTEN_NAVN));
        kusker.add(kuskService.initKusk(BaneType.BESTEFAR_BANEN));
    }

    @EventListener
    @Async
    public void handleNewRound(NyRundeEvent nyRundeEvent){
        MinimalRunde nyrunde = nyRundeEvent.getRunde();
        Kusk kusk = kusker.stream().filter(k ->
                k.getCurrentBane() == nyRundeEvent.getRunde().getBaneType()
        ).findFirst().orElseThrow();

        Runde lastRunde = kusk.getLatest();
        boolean newPB = false;
        // all active kusks store which flash they last saw, without storing it in db!
        if (lastRunde == null){
            kusk.setCurrentFlash(nyRundeEvent.getCurrentFlash());
            Runde nyRunde = new Runde(kusk, nyrunde.getBaneType(),nyrunde.getStart());
            kusk.setLatest(nyRunde);
            rundeRepository.save(nyRunde);
        }
        else if (kusk.getCurrentFlash() == null || !kusk.getCurrentFlash().equals(nyRundeEvent.getCurrentFlash())) {
            kusk.setCurrentFlash(nyRundeEvent.getCurrentFlash());
            lastRunde.setStart(nyrunde.getStart());
            rundeRepository.save(lastRunde);
        }
        // Kusks latest lap is not null and the currentFlash is recognized.
        // todo: kusk may have to store both latest, completed and personal best? augh.
        else {
            Runde nyRunde = new Runde(kusk, nyrunde.getBaneType(),nyrunde.getStart());

            lastRunde.setStop(nyRunde.getStart());
            rundeRepository.save(lastRunde);
            rundeRepository.save(nyRunde);

            rundeRepository.flush();
            publishLydEvent(newPB, nyrunde.getBaneType());
            notifyKuskerChanged();
        }

    }

    @EventListener
    @Async
    public void handleNewKusk(NyKuskEvent newKuskEvent){
        Kusk oldKusk = kusker.stream().filter(k ->
                k.getCurrentBane().equals(newKuskEvent.getKusk().getCurrentBane())).findFirst().orElseThrow();
        kusker.set(kusker.indexOf(oldKusk), newKuskEvent.getKusk());
        oldKusk.setCurrentBane(BaneType.I_DEPO);
        kuskService.saveKusk(oldKusk);
        notifyKuskerChanged();
    }

    @EventListener
    @Async
    public void handleNewLaup(NyLaupEvent newLaupEvent){
        this.laup = newLaupEvent.getLaup();
        for (Kusk kusk : kusker) {
            kusk.setLaup(laup);
        }
    }

    private void publishLydEvent(boolean newPB, BaneType baneType){
        LydType lydType = newPB ? LydType.RECORD : LydType.DEFAULT;
        NyLydEvent lydEvent = new NyLydEvent(this, new Lyd(baneType, lydType));
        publisher.publishEvent(lydEvent);
    }

    @EventListener
    @Async
    public void handleRefreshKusk(RefreshKusk refreshEvent){
        Kusk refreshedKusk = kuskService.findById(refreshEvent.getKusk().getId());
        Optional<Kusk> oldKusk = kusker.stream()
                .filter(kusk -> kusk.getId().equals(refreshEvent.getKusk().getId()))
                        .findFirst();
        if (oldKusk.isEmpty())
            return;
        kusker.set(getKusker().indexOf(oldKusk.get()), refreshedKusk);
        notifyKuskerChanged();
    }

    @EventListener
    @Async
    public void handlerefreshKusks(RefreshKusks refreshEvent){
        kusker.replaceAll(kusk -> kuskService.findById(kusk.getId()));
        notifyKuskerChanged();
    }


        private void notifyKuskerChanged() {
        publisher.publishEvent(new OnKuskerChangedEvent(this, List.copyOf(kusker)));
    }

    public List<KuskDto> getKuskerAsDto() {
        return txTemplate.execute(status ->
                kusker.stream().map(KuskDto::from).toList()
        );
    }

    public record KuskDto(UUID id, String name, BaneType currentBane, List<RundeDto> runder, RundeDto personalBest) {
        public static KuskDto from(Kusk k) {
            return new KuskDto(
                    k.getId(),
                    k.getName(),
                    k.getCurrentBane(),
                    k.getRunder().stream().map(RundeDto::from).toList(),  // forces load
                    k.getPersonalBest() != null ? RundeDto.from(k.getPersonalBest()) : null
            );
        }
    }
    public record RundeDto(UUID id, Long tid) {
        public static RundeDto from(Runde r) {
            return new RundeDto(r.getId(), r.getTid());
        }
    }

}
