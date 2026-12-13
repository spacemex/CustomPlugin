package com.github.spacemex.customplugin.api.jobs.registration;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RegisterComponent {

    RegistrationPhase value();
}