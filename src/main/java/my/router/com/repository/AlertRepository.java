package my.router.com.repository;

import my.router.com.model.NetworkAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<NetworkAlert, Long> {
    List<NetworkAlert> findAllByOrderByCreatedAtDesc();
    long countByAcknowledgedFalse();
}
