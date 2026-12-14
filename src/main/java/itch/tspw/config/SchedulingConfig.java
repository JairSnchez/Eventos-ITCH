package itch.tspw.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Activa las tareas programadas (recordatorios automaticos de eventos)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
