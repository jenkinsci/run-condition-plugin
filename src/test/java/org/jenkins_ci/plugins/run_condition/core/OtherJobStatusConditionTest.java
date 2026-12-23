package org.jenkins_ci.plugins.run_condition.core;

import hudson.model.Item;
import hudson.model.Result;
import hudson.model.StreamBuildListener;
import hudson.model.User;
import hudson.security.ACL;
import hudson.tasks.Shell;
import java.nio.charset.StandardCharsets;
import jenkins.model.Jenkins;
import org.jenkins_ci.plugins.run_condition.BuildStepRunner;
import org.jenkinsci.plugins.conditionalbuildstep.singlestep.SingleConditionalBuilder;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockAuthorizationStrategy;
import org.jvnet.hudson.test.MockBuilder;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.*;

@WithJenkins
class OtherJobStatusConditionTest {
    private final StreamBuildListener listener = new StreamBuildListener(System.out, StandardCharsets.UTF_8);

    @Test
    void onlyMatchesTheLatestFinishedRun(JenkinsRule j) throws Exception {
        var source = j.createFreeStyleProject("develop");
        var caller = j.buildAndAssertSuccess(j.createFreeStyleProject("release"));
        var success = new OtherJobStatusCondition("develop", "SUCCESS");
        assertFalse(success.runPerform(caller, listener));
        assertFalse(new OtherJobStatusCondition("missing", "SUCCESS").runPerform(caller, listener));
        assertFalse(new OtherJobStatusCondition("release", "SUCCESS").runPerform(caller, listener));

        j.buildAndAssertSuccess(source);
        assertTrue(success.runPerform(caller, listener));
        source.getBuildersList().add(TestBuilder.of((build, launcher, log) -> {
            assertFalse(success.runPerform(caller, listener));
        }));
        source.getBuildersList().add(new MockBuilder(Result.UNSTABLE));
        j.assertBuildStatus(Result.UNSTABLE, source.scheduleBuild2(0));
        assertFalse(success.runPerform(caller, listener));
        assertTrue(new OtherJobStatusCondition("develop", "UNSTABLE").runPerform(caller, listener));
    }

    @Test
    void usesBuildPermissionsAndLimitsSystemToPublicJobs(JenkinsRule j) throws Exception {
        var source = j.createFreeStyleProject("develop");
        j.buildAndAssertSuccess(source);
        var release = j.createFreeStyleProject("release");
        var condition = new OtherJobStatusCondition("develop", "SUCCESS");
        release.getBuildersList().add(new SingleConditionalBuilder(
                new MockBuilder(Result.UNSTABLE), condition, new BuildStepRunner.Fail()));
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        var permissions = new MockAuthorizationStrategy()
                .grant(Jenkins.READ).everywhere().toEveryone()
                .grant(Item.READ).onItems(source).to("reader")
                .grant(Item.DISCOVER).onItems(source).to("discoverer");
        j.jenkins.setAuthorizationStrategy(permissions);

        // The default SYSTEM build must skip the step while develop is private.
        var caller = j.buildAndAssertSuccess(release);
        try (var ignored = ACL.as2(User.getById("reader", true).impersonate2())) {
            assertTrue(condition.runPerform(caller, listener));
        }
        try (var ignored = ACL.as2(User.getById("discoverer", true).impersonate2())) {
            assertFalse(condition.runPerform(caller, listener));
        }
        try (var ignored = ACL.as2(ACL.SYSTEM2)) {
            assertFalse(condition.runPerform(caller, listener));
            permissions.grant(Item.READ).onItems(source).toEveryone();
            assertTrue(condition.runPerform(caller, listener));
            assertSame(ACL.SYSTEM2, Jenkins.getAuthentication2());
        }
        j.assertBuildStatus(Result.UNSTABLE, release.scheduleBuild2(0));
    }

    @Test
    void savesJobNameAndSelectedResult(JenkinsRule j) throws Exception {
        var project = j.createFreeStyleProject();
        project.getBuildersList().add(new SingleConditionalBuilder(new Shell("echo example"),
                new OtherJobStatusCondition("team/develop", "FAILURE"), new BuildStepRunner.Fail()));
        j.configRoundtrip(project);
        var step = project.getBuildersList().get(SingleConditionalBuilder.class);
        var condition = assertInstanceOf(OtherJobStatusCondition.class, step.getCondition());
        assertEquals("team/develop", condition.getJobName());
        assertEquals("FAILURE", condition.getResult());
    }
}
