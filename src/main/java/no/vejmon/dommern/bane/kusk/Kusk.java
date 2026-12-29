package no.vejmon.dommern.bane.kusk;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.*;
import no.vejmon.dommern.bane.BaneType;
import no.vejmon.dommern.bane.bil.Bil;
import no.vejmon.dommern.bane.laup.Laup;
import no.vejmon.dommern.bane.runde.Runde;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@ToString(exclude = {"runder", "bil", "laup"})
@NoArgsConstructor
@Getter
@Setter
@Entity
@EntityListeners({KuskEntityListener.class})
public class Kusk {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true)
    private String name =  "ukjent";

    @Email
    private String email;

    @NonNull
    private BaneType currentBane;

    @OneToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private Bil currentBil;

    @OneToMany(mappedBy = "kusk", fetch = FetchType.LAZY, orphanRemoval = true)
    @JsonIgnore
    private List<Bil> bil;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    private Laup laup;

    @OneToMany(mappedBy = "kusk", orphanRemoval = true, fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Runde> runder = new ArrayList<>();

    public Kusk(String name, @NonNull BaneType currentBane) {
        this.name = name;
        this.currentBane = currentBane;
    }

    @Transient
    private UUID currentFlash;

    @Transient
    private Runde latest;

    @Transient
    private Runde personalBest;

    public Runde getPersonalBest() {
        if (personalBest != null) return personalBest;
        return runder.stream()
                .filter(r -> r.getTid() != null)
                .min(Comparator.comparing(Runde::getTid))
                .orElse(null);
    }

    public Runde getLatest() {
        if (latest != null) return latest;
        return runder.stream()
                .min(Comparator.comparing(Runde::getCreated))
                .orElse(null);
    }


    public void declarePersonalBest(Runde runde){
        this.personalBest = runde;
    }

    public boolean setPersonalBest(Runde personalBest) {
        if (personalBest == null || personalBest.getTid() == null)
            return false;
        else if (this.getPersonalBest() == null || (this.getPersonalBest().getTid() > personalBest.getTid())){
            this.personalBest = personalBest;
            return true;
        }
        return false;
    }
}