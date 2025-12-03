package com.example.service;

import com.example.datasource.annotation.DataSource;
import com.example.datasource.util.DataSourceUtil;
import com.example.entity.User;
import com.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
    
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    public User login(String username, String password) {
        User user = userRepository.findByUsername(username);
        if (user != null && user.getPassword().equals(password)) {
            if (user.getCity() != null) {
                DataSourceUtil.switchByCity(user.getCity());
            }
            return user;
        }
        return null;
    }
    
    @DataSource("beijing")
    public User getUserFromBeijing(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    @DataSource("shanghai")
    public User getUserFromShanghai(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    @DataSource("guangzhou")
    public User getUserFromGuangzhou(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    @DataSource("shenzhen")
    public User getUserFromShenzhen(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    public User saveUser(User user) {
        return userRepository.save(user);
    }
    
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
    
}
