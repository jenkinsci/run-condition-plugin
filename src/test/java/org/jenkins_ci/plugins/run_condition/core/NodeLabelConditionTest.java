/*
 * The MIT License
 *
 * Copyright (C) 2026 by the Jenkins project contributors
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

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.StreamBuildListener;
import hudson.slaves.DumbSlave;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@WithJenkins
class NodeLabelConditionTest {

    private JenkinsRule jenkinsRule;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        jenkinsRule = rule;
    }

    @Issue("JENKINS-24108")
    @Test
    void matchesLabelsOfTheBuildNode() throws Exception {
        DumbSlave agent = jenkinsRule.createOnlineSlave();
        agent.setLabelString("linux fast");
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        project.setAssignedNode(agent);
        FreeStyleBuild build = jenkinsRule.buildAndAssertSuccess(project);

        assertTrue(runs(build, "linux"));
        assertTrue(runs(build, "linux && fast"));
        assertTrue(runs(build, "windows || fast"));
        assertTrue(runs(build, agent.getNodeName()));
        assertFalse(runs(build, "windows"));
        assertFalse(runs(build, "linux && !fast"));
    }

    @Test
    void invalidOrEmptyExpressionDoesNotRun() throws Exception {
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        FreeStyleBuild build = jenkinsRule.buildAndAssertSuccess(project);

        assertFalse(runs(build, "linux &&"));
        assertFalse(runs(build, ""));
        assertFalse(runs(build, null));
    }

    @Test
    void controllerBuildMatchesBuiltInLabel() throws Exception {
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        FreeStyleBuild build = jenkinsRule.buildAndAssertSuccess(project);

        // the built-in node always carries its own name as a label
        assertTrue(runs(build, build.getBuiltOn().getSelfLabel().getName()));
    }

    private boolean runs(FreeStyleBuild build, String expression) throws Exception {
        StreamBuildListener listener = new StreamBuildListener(System.out, StandardCharsets.UTF_8);
        return new NodeLabelCondition(expression).runPerform(build, listener);
    }
}
