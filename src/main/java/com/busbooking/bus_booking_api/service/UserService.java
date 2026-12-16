package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.User;
import com.busbooking.bus_booking_api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,PasswordEncoder passwordEncoder){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUser(){
        return userRepository.findAll();
    }

    public User getUserById( Integer id){
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User #" + id + " not found"));
    }

    private void validate(User user, boolean passwordRequired){
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is required");
        }
        if (user.getFirstName() == null || user.getFirstName().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "First name is required");
        }
        if (!"ADMIN".equals(user.getRole()) && !"STAFF".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be ADMIN or STAFF");
        }
        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        if (passwordRequired && !hasPassword) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        }
        if (hasPassword && user.getPassword().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        user.setUsername(user.getUsername().trim());
    }

    public User createUser(User user){
        user.setUserId(null);   // the database makes the ID
        validate(user, true);

        if(userRepository.findByUsername(user.getUsername()).isPresent()){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,"Username already exist"
            );
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }

    public User updateUser( Integer id,User user){
        User existingUser = getUserById(id);
        validate(user, false);

        User usernameOwner = userRepository.findByUsername(user.getUsername()).orElse(null);

        if(usernameOwner != null && !usernameOwner.getUserId().equals(id)){
            throw  new ResponseStatusException(
                    HttpStatus.CONFLICT,"Username already Exist"
            );
        }

        existingUser.setFirstName(user.getFirstName());
        existingUser.setLastName(user.getLastName());
        existingUser.setUsername(user.getUsername());
        // Empty password box = keep the old password.
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            existingUser.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        existingUser.setRole(user.getRole());

        return userRepository.save(existingUser);
    }

    public boolean deleteUserById(Integer id){
        User user = getUserById(id);
        if ("ADMIN".equals(user.getRole())
                && userRepository.findAll().stream().filter(u -> "ADMIN".equals(u.getRole())).count() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete the last admin account");
        }

        userRepository.deleteById(id);
        return true;
    }


}
