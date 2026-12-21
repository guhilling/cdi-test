package de.hilling.junit.cdi.jpa;

import java.io.Serializable;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named("registration")
@SessionScoped
public class RegistrationBean implements Serializable {

    @Inject
    private RegistrationService registrationService;

    private String name;
    private int    age;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String register() {
        registrationService.register(name);
        return "ok";
    }
}
