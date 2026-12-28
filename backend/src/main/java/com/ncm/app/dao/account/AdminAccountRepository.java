package com.ncm.app.dao.account;

import com.ncm.app.model.account.AdminAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccountRepository extends JpaRepository<AdminAccount, UUID> {

  /** Expects the address as {@code EmailAddresses.normalize} writes it. */
  Optional<AdminAccount> findByEmail(String email);
}
