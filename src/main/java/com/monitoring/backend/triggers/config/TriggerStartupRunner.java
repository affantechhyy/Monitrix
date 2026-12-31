package com.monitoring.backend.triggers.config;

import com.monitoring.backend.triggers.model.TriggerDefinition;
import com.monitoring.backend.triggers.service.TriggerSyncService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(3)
public class TriggerStartupRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(TriggerStartupRunner.class);

    private final TriggerXmlLoader triggerXmlLoader;
    private final TriggerSyncService triggerSyncService;

    @Value("${monitoring.trigger-sync.enabled:false}")
    private boolean syncEnabled;

    @Value("${monitoring.trigger-sync.dry-run:true}")
    private boolean dryRun;

    public TriggerStartupRunner(
            TriggerXmlLoader triggerXmlLoader,
            TriggerSyncService triggerSyncService) {

        this.triggerXmlLoader = triggerXmlLoader;
        this.triggerSyncService = triggerSyncService;
    }

    @Override
    public void run(ApplicationArguments args) {

        log.info("========== TRIGGER CONFIGURATION STARTED ==========");

        // Step 1: Load trigger XML
        List<TriggerDefinition> triggers =
                triggerXmlLoader.loadTriggers();

        log.info(
                "Successfully loaded {} trigger definitions from XML.",
                triggers.size()
        );

        if (!syncEnabled) {

            log.info(
                    "Zabbix trigger synchronisation is disabled. "
                            + "XML validation completed only."
            );

            return;
        }

        // Step 2: Synchronise triggers with Zabbix
        log.info("Starting Zabbix trigger synchronisation...");
        log.info("Dry run mode: {}", dryRun);

        triggerSyncService.synchronizeTriggers(triggers, dryRun);

        log.info(
                "========== TRIGGER CONFIGURATION COMPLETED =========="
        );
    }
}
