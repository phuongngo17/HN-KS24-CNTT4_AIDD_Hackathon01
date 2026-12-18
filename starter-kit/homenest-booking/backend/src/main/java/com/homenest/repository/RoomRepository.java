package com.homenest.repository;

import com.homenest.model.Room;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
  List<Room> findAllByOrderByIdAsc();
}
