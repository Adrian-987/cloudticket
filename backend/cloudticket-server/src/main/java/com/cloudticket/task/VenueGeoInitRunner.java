package com.cloudticket.task;

import com.cloudticket.service.VenueGEOService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class VenueGeoInitRunner implements ApplicationRunner {

    @Autowired
    VenueGEOService venueGEOService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        venueGEOService.rebuildAll();
    }
}
