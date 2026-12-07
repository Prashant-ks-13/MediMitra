package com.medimitra.notification;

import com.medimitra.common.messaging.EnableMediMitraMessaging;
import com.medimitra.common.security.EnableMediMitraSecurity;
import com.medimitra.common.web.EnableMediMitraWeb;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * This service owns no JPA entities of its own — its only persisted state is
 * {@code @EnableMediMitraMessaging}'s {@code ProcessedEvent} dedupe table, already covered by that
 * annotation's own default {@code @EntityScan}/{@code @EnableJpaRepositories} (scoped to
 * {@code com.medimitra.common.messaging}), so unlike every other service in this codebase there is
 * nothing to redeclare/combine here.
 */
@SpringBootApplication
@EnableMediMitraMessaging
@EnableMediMitraSecurity
@EnableMediMitraWeb
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
