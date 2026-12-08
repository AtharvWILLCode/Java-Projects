package com.example.IronWall.Repository;

import com.example.IronWall.Entities.Request;
import com.example.IronWall.Entities.UserAccount;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RequestRepository extends MongoRepository<Request, String> {

    List<Request> findByStatus(String pending);
}
