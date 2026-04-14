package com.example.marketshop.repositories;

import com.example.marketshop.models._Role;
import com.example.marketshop.models._User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<_User,Long> {
    Optional<_User> findByUserName (String Username);
    Optional<_User> findByEmail (String Email);
    List<_User> findByRole(_Role role);

    boolean existsByEmail(String email);

    boolean existsByUserName(String userName);
}
