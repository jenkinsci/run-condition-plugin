package org.jenkins_ci.plugins.run_condition;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.BuildStepListener;
import hudson.model.Result;
import hudson.tasks.BuildStep;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.jenkins_ci.plugins.run_condition.core.AlwaysRun;
import org.jenkins_ci.plugins.run_condition.core.NeverRun;
import org.jenkinsci.plugins.conditionalbuildstep.ConditionalBuilder;
import org.jenkinsci.plugins.conditionalbuildstep.singlestep.SingleConditionalBuilder;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockBuilder;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.TestExtension;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;

@WithJenkins
public class BuildStepListenerTest {

    @TestExtension
    public static class Recorder extends BuildStepListener {
        final List<String> events = new ArrayList<>();

        @Override
        public void started(AbstractBuild build, BuildStep step, BuildListener listener) {
            events.add("start " + step.getClass().getSimpleName());
        }

        @Override
        public void finished(AbstractBuild build, BuildStep step, BuildListener listener, boolean result) {
            events.add("finish " + step.getClass().getSimpleName() + " " + result);
        }
    }

    @Test
    void onlyReportsExecutedSteps(JenkinsRule j) throws Exception {
        var project = j.createFreeStyleProject();
        project.getBuildersList().add(new SingleConditionalBuilder(
                new MockBuilder(Result.SUCCESS), new AlwaysRun(), new BuildStepRunner.Fail()));
        project.getBuildersList().add(new SingleConditionalBuilder(
                new MockBuilder(Result.FAILURE), new NeverRun(), new BuildStepRunner.Fail()));
        j.buildAndAssertSuccess(project);
        assertEquals(List.of(
                "start SingleConditionalBuilder", "start MockBuilder", "finish MockBuilder true",
                "finish SingleConditionalBuilder true", "start SingleConditionalBuilder",
                "finish SingleConditionalBuilder true"), BuildStepListener.all().get(Recorder.class).events);
    }

    @Test
    void reportsTheGroupPassedToTheRunner(JenkinsRule j) throws Exception {
        var project = j.createFreeStyleProject();
        project.getBuildersList().add(new ConditionalBuilder(new AlwaysRun(), new BuildStepRunner.Fail(),
                List.of(new MockBuilder(Result.SUCCESS), new MockBuilder(Result.SUCCESS))));
        j.buildAndAssertSuccess(project);
        assertEquals(List.of("start ConditionalBuilder", "start BuilderChain",
                "finish BuilderChain true", "finish ConditionalBuilder true"),
                BuildStepListener.all().get(Recorder.class).events);
    }

    @Test
    void reportsFailureWhenStepReturnsFalseOrThrows(JenkinsRule j) throws Exception {
        var events = BuildStepListener.all().get(Recorder.class).events;
        for (boolean throwException : new boolean[] {false, true}) {
            var project = j.createFreeStyleProject();
            project.getBuildersList().add(new SingleConditionalBuilder(
                    new FailingStep(throwException), new AlwaysRun(), new BuildStepRunner.Fail()));
            events.clear();
            var build = j.assertBuildStatus(Result.FAILURE, project.scheduleBuild2(0));
            if (throwException) {
                j.assertLogContains("Nested step failed", build);
            }
            assertEquals(List.of("start FailingStep", "finish FailingStep false"),
                    events.stream().filter(event -> event.contains("FailingStep")).toList());
        }
    }

    private static class FailingStep extends TestBuilder {
        private final boolean throwException;

        FailingStep(boolean throwException) {
            this.throwException = throwException;
        }

        @Override
        public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener) throws IOException {
            if (throwException) {
                throw new IOException("Nested step failed");
            }
            return false;
        }
    }
}
