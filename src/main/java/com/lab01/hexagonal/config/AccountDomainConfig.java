package com.lab01.hexagonal.config;

import com.lab01.hexagonal.domain.port.in.TransferMoneyUseCase;
import com.lab01.hexagonal.domain.port.out.LoadAccountPort;
import com.lab01.hexagonal.domain.port.out.SaveAccountPort;
import com.lab01.hexagonal.domain.service.TransferService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountDomainConfig {

    // Registra a regra de negócio pura no Spring através da Porta de Entrada
    @Bean
    public TransferMoneyUseCase transferMoneyUseCase(
            LoadAccountPort loadAccountPort,
            SaveAccountPort saveAccountPort) {
        return new TransferService(loadAccountPort, saveAccountPort);
    }
}