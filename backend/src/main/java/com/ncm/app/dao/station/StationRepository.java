package com.ncm.app.dao.station;

import com.ncm.app.model.station.Station;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StationRepository extends JpaRepository<Station, Long> {}
