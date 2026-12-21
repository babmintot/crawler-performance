package com.example.crawler.repository;

import com.example.crawler.entity.ContactDataEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContactDataJpaRepository extends JpaRepository<ContactDataEntity, Long> {

    // ДЗ №8: методы для бенчмарка
    @Query("SELECT c FROM ContactDataEntity c WHERE c.contactValue = :value")
    ContactDataEntity findFirstByValue(@Param("value") String value);

    @Query("SELECT c FROM ContactDataEntity c WHERE c.contactType = :type")
    List<ContactDataEntity> findAllByType(@Param("type") String type);

    // ДЗ №10, Шаг 4: @EntityGraph устраняет N+1 при выборке с lazy-связями
    @EntityGraph(attributePaths = {"sourceUrl", "contactType", "contactValue", "foundAt"})
    @Query("SELECT c FROM ContactDataEntity c WHERE c.contactType = :type")
    List<ContactDataEntity> findAllByTypeWithGraph(@Param("type") String type);
}