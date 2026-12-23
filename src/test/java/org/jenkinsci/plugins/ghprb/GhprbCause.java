package org.jenkinsci.plugins.ghprb;

import hudson.model.Cause;

// Test the optional cause by its class name without loading the GHPRB plugin.
public final class GhprbCause extends Cause {
    @Override
    public String getShortDescription() {
        return "Pull request";
    }
}
