package com.ops.service;
import com.ops.model.*;
import com.ops.repository.RuleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
@Component
public class RuleSeeder implements CommandLineRunner {
    private final RuleRepository rules;
    public RuleSeeder(RuleRepository rules) { this.rules = rules; }
    @Override public void run(String... args) {
        if (rules.count() != 0) return;
        Rule temperature = new Rule();
        temperature.setName("High Temperature Alert"); temperature.setRuleType(RuleType.THRESHOLD);
        temperature.setMetricKey("temperature"); temperature.setOperator(">"); temperature.setThresholdValue(80.0);
        temperature.setEnabled(true); rules.save(temperature);
        Rule offline = new Rule();
        offline.setName("Device Offline Alert"); offline.setRuleType(RuleType.OFFLINE);
        offline.setOfflineTimeoutSeconds(30L); offline.setEnabled(true); rules.save(offline);
    }
}
