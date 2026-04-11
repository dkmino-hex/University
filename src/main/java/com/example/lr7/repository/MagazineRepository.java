package com.example.lr7.repository;

import com.example.lr7.model.Magazine;
import jakarta.persistence.EntityManagerFactory;

public class MagazineRepository extends EditionEntityRepository<Magazine> {
    public MagazineRepository(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory, Magazine.class);
    }
}
