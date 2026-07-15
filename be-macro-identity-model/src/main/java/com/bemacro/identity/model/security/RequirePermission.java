package com.bemacro.identity.model.security;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface RequirePermission {

    String value();

    String scopeType() default "ORGANIZATION";

    String principalType() default "USER";
}