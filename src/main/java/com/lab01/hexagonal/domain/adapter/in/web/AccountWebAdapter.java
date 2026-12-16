package com.lab01.hexagonal.domain.adapter.in.web;

import com.lab01.hexagonal.domain.port.in.TransferMoneyUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hex/accounts")
@RequiredArgsConstructor
public class AccountWebAdapter {

    private final TransferMoneyUseCase transferMoneyUseCase;

    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(@RequestBody TransferRequest request) {
        transferMoneyUseCase.transfer(
                request.sourceAccountId(),
                request.targetAccountId(),
                request.amount()
        );
        return ResponseEntity.ok().build();
    }
}