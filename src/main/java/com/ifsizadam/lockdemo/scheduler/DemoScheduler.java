package com.ifsizadam.lockdemo.scheduler;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
public class DemoScheduler {

    private static final String EVERY_1_MINUTE = "PT1M";
    private static final String EVERY_2_MINUTES = "PT2M";

    @Value("${instance.name:unknown}")
    private String instanceName;

    @Scheduled(fixedRateString = EVERY_1_MINUTE)
    @SchedulerLock(name = "firstJob", lockAtLeastFor = "PT5S", lockAtMostFor = "PT55S")
    public void firstJob() {
        log.info("[{}] firstJob çalıştı: {}", instanceName, LocalDateTime.now());
    }

    @Scheduled(fixedRateString = EVERY_2_MINUTES)
    @SchedulerLock(name = "secondJob", lockAtLeastFor = "PT5S", lockAtMostFor = "PT115S")
    public void secondJob() {
        log.info("[{}] secondJob çalıştı: {}", instanceName, LocalDateTime.now());
    }
}
