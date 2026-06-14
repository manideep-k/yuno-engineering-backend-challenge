package com.nimbus.reconciliation.config;

import com.nimbus.reconciliation.repository.ReconciliationSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class ReconciliationSettingsSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationSettingsSeeder.class);

    private final ReconciliationSettingsRepository settingsRepository;

    public ReconciliationSettingsSeeder(ReconciliationSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @Override
    public void run(String... args) {
        if (settingsRepository.find().isPresent()) {
            return;
        }
        settingsRepository.save(ReconciliationSettingsDefaults.create());
        log.info("Seeded default reconciliation settings into repository");
    }
}
