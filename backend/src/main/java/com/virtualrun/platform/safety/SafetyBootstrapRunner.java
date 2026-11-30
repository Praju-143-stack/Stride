package com.virtualrun.platform.safety;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class SafetyBootstrapRunner implements CommandLineRunner {

    public static final Long DEFAULT_CONFIG_ID = 1L;

    private final EmergencyConfigurationRepository configRepository;

    public SafetyBootstrapRunner(EmergencyConfigurationRepository configRepository) {
        this.configRepository = configRepository;
    }

    @Override
    public void run(String... args) {
        if (configRepository.existsById(DEFAULT_CONFIG_ID)) {
            return;
        }
        EmergencyConfiguration cfg = new EmergencyConfiguration();
        cfg.setId(DEFAULT_CONFIG_ID);
        cfg.setRegionLabel("India (Configurable by Admin)");
        cfg.setEmergencyServiceNumber("112");
        cfg.setAmbulanceNumber("108");
        cfg.setAvailabilityNotice(
                "Regional emergency numbers depend on your country or territory (e.g. 112/108 in India, 911 in US/Canada, 999 in UK, 000 in Australia). Verify local emergency coverage before running."
        );
        cfg.setFirstAidGuidance(
                "Stop running immediately and move to a safe, shaded area away from traffic. Loosen tight gear, sit or lie flat if dizzy, apply cool water to neck/wrists if overheated, and elevate an injured ankle if swelling occurs."
        );
        cfg.setHeatExhaustionSigns(
                "Heavy sweating, weakness or sudden fatigue, dizziness, nausea, cold/clammy skin, headache, or muscle cramps. Stop running, hydrate with small sips of water or electrolytes, and cool down right away."
        );
        cfg.setDehydrationSigns(
                "Dry mouth, dark urine or lack of urination, extreme thirst, headache, lightheadedness, and rapid heart rate that does not settle when slowing down."
        );
        cfg.setWhenToStop(
                "Stop running at once if you experience chest pain or pressure, severe shortness of breath, sudden confusion, fainting, blurred vision, uncontrolled shivering, or sharp joint/bone pain."
        );
        cfg.setSeekHelpGuidance(
                "Information here is general runner safety guidance and does not replace professional medical advice or diagnosis. Ask bystanders for help or contact emergency medical personnel whenever symptoms worsen or fail to improve with rest."
        );
        cfg.setEmergencyInstructions(
                "1. Pause or stop in a visible safe spot. 2. Dial local emergency services (112) or ambulance (108) via your phone. 3. Share your live GPS coordinates or landmark with your emergency contact or responder."
        );
        configRepository.save(cfg);
    }
}
