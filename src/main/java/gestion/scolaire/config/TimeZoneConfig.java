package gestion.scolaire.config;

import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/** Configuration temporelle indépendante du pays d'hébergement du serveur. */
@Configuration
public class TimeZoneConfig {

    private final ZoneId applicationZone;

    public TimeZoneConfig(@Value("${app.time-zone:Africa/Bamako}") String zoneId) {
        this.applicationZone = ZoneId.of(zoneId);
    }

    @PostConstruct
    void configureDefaultTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone(applicationZone));
    }

    @Bean
    public Clock applicationClock() {
        return Clock.system(applicationZone);
    }
}
