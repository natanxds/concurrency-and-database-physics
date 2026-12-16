package com.lab01.hexagonal.domain.port.out.persistence;

import com.lab01.hexagonal.domain.model.BankAccount;
import com.lab01.hexagonal.domain.port.out.LoadAccountPort;
import com.lab01.hexagonal.domain.port.out.SaveAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AccountPersistenceAdapter implements LoadAccountPort, SaveAccountPort {

    private final SpringDataAccountRepository repository;

    @Override
    public Optional<BankAccount> load(Long accountId) {
        return repository.findById(accountId)
                .map(entity -> new BankAccount(entity.getId(), entity.getBalance()));
    }

    @Override
    public void save(BankAccount account) {
        AccountJpaEntity entity = new AccountJpaEntity(account.getId(), account.getBalance());
        repository.save(entity);
    }
}