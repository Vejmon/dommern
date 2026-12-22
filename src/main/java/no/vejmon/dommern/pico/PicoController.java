package no.vejmon.dommern.pico;


import no.vejmon.dommern.lyttere.PicoUSBLytter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Profile({"pico", "local"})
@Controller
@RequestMapping("/pico")
public class PicoController {

    private final PicoService picoService;
    private final PicoUSBLytter picoUSBLytter;

    public PicoController(PicoService picoService, PicoUSBLytter picoUSBLytter) {
        this.picoService = picoService;
        this.picoUSBLytter = picoUSBLytter;
    }

    @GetMapping("/stop")
    public @ResponseBody String stop() throws IOException, InterruptedException {
        picoUSBLytter.stop();
        picoService.stop();
        return "stopping";
    }

    @GetMapping("/start")
    public @ResponseBody String start() throws IOException, InterruptedException {
        picoService.start();
        TimeUnit.SECONDS.sleep(2);
        picoUSBLytter.listen();
        return "starting";
    }

    @GetMapping("/flash")
    public @ResponseBody void flash() throws IOException, InterruptedException {
        picoService.restartListener();
    }

}
