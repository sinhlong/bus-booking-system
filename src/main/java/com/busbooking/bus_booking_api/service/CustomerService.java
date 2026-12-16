package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Customer;
import com.busbooking.bus_booking_api.repository.BookingRepository;
import com.busbooking.bus_booking_api.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    public CustomerService(CustomerRepository customerRepository, BookingRepository bookingRepository){
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Customer> getAllCustomer(){
        return customerRepository.findAll();
    }

    private void validate(Customer c){
        require(!isBlank(c.getCustomerName()), "Customer name is required");
        require(isValidPhone(c.getCustomerNumberPhone()), "Phone number must be 8 to 10 digits");
        require(!isBlank(c.getCustomerGender()), "Gender is required");
        require(!isBlank(c.getCustomerAddress()), "Address is required");
        c.setCustomerName(c.getCustomerName().trim());
        c.setCustomerNumberPhone(c.getCustomerNumberPhone().trim());
    }

    public Customer createCustomer(Customer customer){
        customer.setCustomerId(null);   // the database makes the ID
        validate(customer);
        return customerRepository.save(customer);
    }

    public Customer getCustomerById(Integer id){
        return customerRepository.findById(id)
                .orElseThrow(() -> notFound("Customer #" + id + " not found"));
    }

    public Customer updateCustomer(Integer id, Customer customer){
        Customer existingCustomer = getCustomerById(id);
        validate(customer);
        existingCustomer.setCustomerName(customer.getCustomerName());
        existingCustomer.setCustomerNumberPhone(customer.getCustomerNumberPhone());
        existingCustomer.setCustomerGender(customer.getCustomerGender());
        existingCustomer.setCustomerAddress(customer.getCustomerAddress());
        return customerRepository.save(existingCustomer);
    }

    public boolean deleteCustomer(Integer id){
        getCustomerById(id);
        if (bookingRepository.existsByCustomer_CustomerId(id)) {
            throw conflict("This customer has bookings and cannot be deleted");
        }
        customerRepository.deleteById(id);
        return true;
    }
}
