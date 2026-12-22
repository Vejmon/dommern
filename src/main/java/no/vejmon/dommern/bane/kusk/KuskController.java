package no.vejmon.dommern.bane.kusk;


import org.springframework.data.rest.webmvc.RepositoryRestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.UUID;

@RepositoryRestController("kusks")
public class KuskController {

    public final KuskService  kuskService;

    public KuskController(KuskService kuskService) {
        this.kuskService = kuskService;
    }

    @DeleteMapping("/all")
    @ResponseBody
    public void deleteAll() {
        kuskService.scrapAllRunder();
    }

    @DeleteMapping("/all/{kuskId}")
    @ResponseBody
    public void deleteLaps(@PathVariable UUID kuskId) {
        kuskService.scrapAllRunder(kuskId);
    }

}
