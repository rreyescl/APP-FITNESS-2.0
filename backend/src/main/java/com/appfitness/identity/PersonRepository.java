package com.appfitness.identity;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PersonRepository extends JpaRepository<Person, UUID> {
    Optional<Person> findByEmailNormalized(String emailNormalized);
}
