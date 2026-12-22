package no.vejmon.dommern.bane.kusk;

import no.vejmon.dommern.bane.BaneType;
import no.vejmon.dommern.bane.runde.Runde;
import no.vejmon.dommern.bane.runde.RundeRepository;
import no.vejmon.dommern.judge.NyKuskEvent;
import no.vejmon.dommern.judge.RefreshKusks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class KuskService {

    private final KuskRepository kuskRepository;
    private final RundeRepository rundeRepository;
    private final ApplicationEventPublisher publisher;

    public KuskService(KuskRepository kuskRepository,
                       RundeRepository rundeRepository,
                       ApplicationEventPublisher publisher) {
        this.kuskRepository = kuskRepository;
        this.rundeRepository = rundeRepository;
        this.publisher = publisher;
    }

    public List<Runde> findLastRunde(Kusk kusk) {
        return rundeRepository.findTopByKuskOrderByStartDesc(kusk);
    }

    public void placeAllKusksInDepo(){
        List<Kusk> allKusks = kuskRepository.findAll();
        allKusks.forEach(kusk -> {
            kusk.setCurrentBane(BaneType.I_DEPO);
        });
        kuskRepository.saveAll(allKusks);
    }

    public Kusk initKusk(BaneType baneType){
        Kusk kusk =  kuskRepository.findByName(baneType.name()).orElseGet(() ->
            new Kusk(baneType.name(), baneType)
        );
        kusk.setCurrentBane(baneType);
        return kuskRepository.save(kusk);
    }

    public void saveLaps(List<Runde> runde){
        rundeRepository.saveAll(runde);
    }

    public void replaceKusk(Kusk newKusk){
        publisher.publishEvent(new NyKuskEvent(this, newKusk));
    }

    public Kusk saveKusk(Kusk kusk){
        return kuskRepository.save(kusk);
    }

    public Kusk findByName(String name){
        return kuskRepository.findByName(name).orElseThrow();
    }
    public Kusk findById(UUID id){
        return kuskRepository.findById(id).orElseThrow();
    }


    public void scrapAllRunder(UUID kuskid){
        Kusk kusk = kuskRepository.findById(kuskid).orElseThrow();
        kusk.setPersonalBest(null);
        kusk.setLatest(null);
        kusk.getRunder().clear();
        kuskRepository.saveAndFlush(kusk);
        publisher.publishEvent(new RefreshKusks(this));
    }

    public void scrapAllRunder() {
        List<Kusk> kusks = kuskRepository.findAll();
        kusks.forEach(kusk -> {
            kusk.setPersonalBest(null);
            kusk.setLatest(null);
            kusk.getRunder().clear();
        });
        kuskRepository.saveAllAndFlush(kusks);
        publisher.publishEvent(new RefreshKusks(this));
    }
}
