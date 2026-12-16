package com.onlinestore.auth.data;

import com.onlinestore.auth.data.entity.AuthProvider;
import com.onlinestore.auth.data.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UserEntity> findByProviderAndProviderId(AuthProvider provider, String providerId);
}
