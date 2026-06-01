package com.example.purplle.repository;

import com.example.purplle.entity.StoreEvent;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StoreEventRepository extends JpaRepository<StoreEvent, Long> {
    Optional<StoreEvent> findByEventId(String eventId);

    List<StoreEvent> findByStoreIdAndEventTimestampBetweenOrderByEventTimestampAsc(
            String storeId,
            Instant from,
            Instant to
    );

    List<StoreEvent> findTop100ByStoreIdOrderByEventTimestampDesc(String storeId);

    @Query("select distinct e.storeId from StoreEvent e")
    List<String> findDistinctStoreIds();

    Optional<StoreEvent> findTopByStoreIdOrderByEventTimestampDesc(String storeId);
}
