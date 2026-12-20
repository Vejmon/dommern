package no.vejmon.dommern.bane.runde;

import jakarta.persistence.*;
import lombok.*;
import no.vejmon.dommern.bane.BaneType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static no.vejmon.dommern.bane.BaneType.UTENFOR_BANEN;

@Getter
@Setter
@MappedSuperclass
@RequiredArgsConstructor
@NoArgsConstructor
public class MinimalRunde {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private Instant created = Instant.now();
    // Long provided by pico2
    private Long start;
    private Long stop;
    @NonNull
    private BaneType baneType;

    @Transient
    private Long tid;

    public Long getTid(){
        if (stop == null) return null;
        return stop - start;
    }

    public Long getStartMillis(){
        if (start == null) return null;
        return start / 1000;
    }

    public MinimalRunde(BaneType baneType, Long picoMicros){
        this.baneType = baneType;
        this.start = picoMicros;
    }

    public static BaneType hentBaneType(int keyCode, List<BaneType> baneList) {
        return baneList.stream()
                .filter(baneType -> baneType.getGpioPin() == keyCode)
                .findFirst()
                .orElse(UTENFOR_BANEN);
    }
}
