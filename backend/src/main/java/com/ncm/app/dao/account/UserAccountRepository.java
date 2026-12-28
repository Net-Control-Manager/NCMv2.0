package com.ncm.app.dao.account;

import com.ncm.app.model.account.UserAccount;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

  /**
   * Also finds suspended and deleted accounts. Expects the address as {@code
   * EmailAddresses.normalize} writes it.
   */
  boolean existsByEmail(String email);
}
