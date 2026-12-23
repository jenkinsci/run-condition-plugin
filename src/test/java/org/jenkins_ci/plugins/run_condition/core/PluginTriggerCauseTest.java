package org.jenkins_ci.plugins.run_condition.core;

import hudson.model.Cause;
import hudson.model.CauseAction;
import hudson.model.StreamBuildListener;
import java.nio.charset.StandardCharsets;
import org.jenkinsci.plugins.ghprb.GhprbCause;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@WithJenkins
class PluginTriggerCauseTest {

    @Test
    void matchesDeclaredAndInheritedTriggerNames(JenkinsRule j) throws Exception {
        var build = j.buildAndAssertSuccess(j.createFreeStyleProject());
        var listener = new StreamBuildListener(System.out, StandardCharsets.UTF_8);
        var file = new CauseCondition("FS_CAUSE", false);
        var url = new CauseCondition("URL_CAUSE", false);

        build.replaceAction(new CauseAction(new TriggerCause("FSTrigger")));
        assertTrue(file.runPerform(build, listener));
        assertFalse(url.runPerform(build, listener));

        build.replaceAction(new CauseAction(new UrlCause()));
        assertTrue(url.runPerform(build, listener));
        assertFalse(file.runPerform(build, listener));
    }

    @Test
    void recognizesOnlyGitHubPullRequestBuilderCauses(JenkinsRule j) throws Exception {
        var build = j.buildAndAssertSuccess(j.createFreeStyleProject());
        var listener = new StreamBuildListener(System.out, StandardCharsets.UTF_8);
        var github = new CauseCondition("GHPRB_CAUSE", true);
        var url = new CauseCondition("URL_CAUSE", false);

        build.replaceAction(new CauseAction(new GhprbCause()));
        assertTrue(github.runPerform(build, listener));
        assertFalse(url.runPerform(build, listener));

        build.replaceAction(new CauseAction(new UrlCause()));
        assertFalse(github.runPerform(build, listener));
        build.replaceAction(new CauseAction(new GhprbCause(), new UrlCause()));
        assertFalse(github.runPerform(build, listener));
        assertTrue(new CauseCondition("GHPRB_CAUSE", false).runPerform(build, listener));
    }

    public static class TriggerCause extends Cause {
        private final String name;

        TriggerCause(String name) {
            this.name = name;
        }

        public String getTriggerName() {
            return name;
        }

        @Override
        public String getShortDescription() {
            return name;
        }
    }

    // URLTriggerCause inherits the getter from XTriggerCause.
    public static final class UrlCause extends TriggerCause {
        UrlCause() {
            super("URLTrigger");
        }
    }
}
