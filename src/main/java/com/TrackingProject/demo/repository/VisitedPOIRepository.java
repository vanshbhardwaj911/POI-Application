package com.TrackingProject.demo.repository;
import com.TrackingProject.demo.entity.VisitedPOI;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VisitedPOIRepository extends JpaRepository<VisitedPOI, Long> {

    List<VisitedPOI> findByUserId(Long userId);
}
