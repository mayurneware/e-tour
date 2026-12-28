package com.etour;

import java.security.Principal;

record AccountIdentity(String subject, String name, String email) implements Principal {
    @Override
    public String getName() {
        return subject;
    }
}
