package my.router.com.repository;

import my.router.com.model.ConnectedDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeviceRepository extends JpaRepository<ConnectedDevice, Long> {
    Optional<ConnectedDevice> findByMacAddress(String macAddress);
}
