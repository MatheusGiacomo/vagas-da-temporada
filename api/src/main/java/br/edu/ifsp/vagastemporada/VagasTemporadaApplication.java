package br.edu.ifsp.vagastemporada;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // limpeza periodica dos curriculos sem candidatura (ArquivoService)
public class VagasTemporadaApplication {

    public static void main(String[] args) {
        SpringApplication.run(VagasTemporadaApplication.class, args);
    }
}
