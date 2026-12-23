/*
 * The MIT License
 *
 * Copyright (C) 2012 by Chris Johnson, Anthony Robinson
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package org.jenkins_ci.plugins.run_condition.core;

import hudson.model.BuildListener;
import hudson.model.FreeStyleBuild;
import hudson.model.Result;
import hudson.tasks.Shell;
import java.util.ArrayList;
import java.util.List;
import org.jenkins_ci.plugins.run_condition.BuildStepRunner;
import org.jenkins_ci.plugins.run_condition.logic.And;
import org.jenkins_ci.plugins.run_condition.logic.ConditionContainer;
import org.jenkinsci.plugins.conditionalbuildstep.singlestep.SingleConditionalBuilder;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.easymock.EasyMock.*;
import static org.junit.jupiter.api.Assertions.*;

class PreviousBuildStatusConditionTest {

    @Test
    @WithJenkins
    void checksPreviousResultInFreestyleJobs(JenkinsRule j) throws Exception {
        var project = j.createFreeStyleProject();
        project.getBuildersList().add(new SingleConditionalBuilder(new MockBuilder(Result.UNSTABLE),
                new PreviousBuildStatusCondition("SUCCESS"), new BuildStepRunner.Fail()));

        j.buildAndAssertSuccess(project);
        j.assertBuildStatus(Result.UNSTABLE, project.scheduleBuild2(0));
        j.buildAndAssertSuccess(project);
    }

    @Test
    @WithJenkins
    void keepsSelectedResultWhenSavingJob(JenkinsRule j) throws Exception {
        var project = j.createFreeStyleProject();
        project.getBuildersList().add(new SingleConditionalBuilder(new Shell("echo example"),
                new PreviousBuildStatusCondition("UNSTABLE"), new BuildStepRunner.Fail()));

        j.configRoundtrip(project);
        var step = project.getBuildersList().get(SingleConditionalBuilder.class);
        var condition = assertInstanceOf(PreviousBuildStatusCondition.class, step.getCondition());
        assertEquals("UNSTABLE", condition.getResult());
    }

    @Test
    void noPreviousCompletedBuildDoesNotMatch() throws Exception {
        FreeStyleBuild build = createMock(FreeStyleBuild.class);
        expect(build.getPreviousBuild()).andReturn(null);
        replay(build);
        assertFalse(new PreviousBuildStatusCondition("SUCCESS").runPerform(build, listener()));
        verify(build);
    }

    @Test
    void combineWithCurrentStatusToSelectTransitions() throws Exception {
        assertTrue(matches(Result.SUCCESS, Result.FAILURE, "SUCCESS", "FAILURE"));
        assertTrue(matches(Result.FAILURE, Result.UNSTABLE, "FAILURE", "UNSTABLE"));
        assertFalse(matches(Result.FAILURE, Result.FAILURE, "SUCCESS", "FAILURE"));
        assertFalse(matches(Result.SUCCESS, Result.SUCCESS, "SUCCESS", "FAILURE"));
    }

    @Test
    void previousFailureDoesNotChangeCurrentBuildStatus() throws Exception {
        assertTrue(matches(Result.FAILURE, null, "FAILURE", "SUCCESS"));
        assertFalse(matches(Result.FAILURE, null, "SUCCESS", "SUCCESS"));
    }

    @Test
    void skipsBuildsStillRunning() {
        FreeStyleBuild build = createMock(FreeStyleBuild.class);
        FreeStyleBuild running = createMock(FreeStyleBuild.class);
        FreeStyleBuild completed = createMock(FreeStyleBuild.class);
        expect(build.getPreviousBuild()).andReturn(running);
        expect(running.isBuilding()).andReturn(true);
        expect(running.getPreviousBuild()).andReturn(completed);
        expect(completed.isBuilding()).andReturn(false);
        expect(completed.getResult()).andReturn(Result.SUCCESS);
        replay(build, running, completed);
        assertTrue(new PreviousBuildStatusCondition("SUCCESS").runPerform(build, listener()));
        verify(build, running, completed);
    }

    @Test
    void rejectsUnknownResults() {
        assertThrows(RuntimeException.class, () -> new PreviousBuildStatusCondition("UNKNOWN"));
    }

    private boolean matches(Result from, Result to, String expectedFrom, String expectedTo) throws Exception {
        FreeStyleBuild previous = createMock(FreeStyleBuild.class);
        FreeStyleBuild build = createMock(FreeStyleBuild.class);
        expect(build.getPreviousBuild()).andReturn(previous);
        expect(previous.isBuilding()).andReturn(false);
        expect(previous.getResult()).andReturn(from).anyTimes();
        expect(build.getResult()).andReturn(to).anyTimes();
        replay(previous, build);

        And transition = new And(new ArrayList<>(List.of(
                new ConditionContainer(new PreviousBuildStatusCondition(expectedFrom)),
                new ConditionContainer(new StatusCondition(expectedTo, expectedTo)))));
        boolean matches = transition.runPerform(build, listener());
        verify(previous, build);
        return matches;
    }

    private BuildListener listener() {
        BuildListener listener = createMock(BuildListener.class);
        expect(listener.getLogger()).andReturn(System.out).anyTimes();
        replay(listener);
        return listener;
    }
}
