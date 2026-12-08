package com.example.IronWall.Service;

import com.example.IronWall.Entities.Request;
import com.example.IronWall.Repository.RequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RequestService {
    private final RequestRepository requestRepository;

    public RequestService(RequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }
    public List<Request> getPendingRequests(){
        return requestRepository.findByStatus("PENDING");
    }
    public List<Request> getApprovedRequests(){
        return requestRepository.findByStatus("APPROVED");
    }
    public List<Request> getRejectedRequests(){
        return requestRepository.findByStatus("REJECTED");
    }
    public Request save(Request request){
        return requestRepository.save(request);
    }
}
