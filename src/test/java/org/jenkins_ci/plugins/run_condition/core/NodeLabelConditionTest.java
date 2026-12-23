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

import hudson.model.Cause;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.ParametersAction;
import hudson.model.ParametersDefinitionProperty;
import hudson.model.Result;
import hudson.model.StringParameterDefinition;
import hudson.model.StringParameterValue;
import java.util.Collections;
import org.jenkins_ci.plugins.run_condition.BuildStepRunner;
import org.jenkinsci.plugins.conditionalbuildstep.ConditionalBuilder;
import org.jvnet.hudson.test.MockBuilder;
import hudson.model.StreamBuildListener;
import hudson.slaves.DumbSlave;
import hudson.util.FormValidation;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void blankExpressionIsAValidationError() throws Exception {
        NodeLabelCondition.NodeLabelConditionDescriptor descriptor = jenkinsRule.jenkins
                .getDescriptorByType(NodeLabelCondition.NodeLabelConditionDescriptor.class);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckLabelExpression(null, "").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckLabelExpression(null, "  ").kind);
        assertEquals(FormValidation.Kind.OK, descriptor.doCheckLabelExpression(null, "linux && fast").kind);
        assertEquals(FormValidation.Kind.OK, descriptor.doCheckLabelExpression(null, "${NODE_LABEL}").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckLabelExpression(null, "linux &&").kind);
    }

    @Test
    void buildParameterInLabelExpressionControlsTheStep() throws Exception {
        DumbSlave agent = jenkinsRule.createOnlineSlave(hudson.model.Label.get("linux"));
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        project.setAssignedNode(agent);
        project.addProperty(new ParametersDefinitionProperty(new StringParameterDefinition("NODE_LABEL", "")));
        project.getBuildersList().add(new ConditionalBuilder(new NodeLabelCondition("${NODE_LABEL}"),
                new BuildStepRunner.Run(), Collections.singletonList(new MockBuilder(Result.UNSTABLE))));

        // the step runs when the parameter matches the node, so the mock builder marks the build unstable
        FreeStyleBuild matching = project.scheduleBuild2(0, new Cause.UserIdCause(),
                new ParametersAction(new StringParameterValue("NODE_LABEL", "linux"))).get();
        jenkinsRule.assertBuildStatus(Result.UNSTABLE, matching);

        // and it is skipped when it does not match
        FreeStyleBuild other = project.scheduleBuild2(0, new Cause.UserIdCause(),
                new ParametersAction(new StringParameterValue("NODE_LABEL", "windows"))).get();
        jenkinsRule.assertBuildStatus(Result.SUCCESS, other);
    }

    @Test
    void escapedParameterInLabelExpressionIsNotExpanded() throws Exception {
        DumbSlave agent = jenkinsRule.createOnlineSlave(hudson.model.Label.get("linux"));
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        project.setAssignedNode(agent);
        project.addProperty(new ParametersDefinitionProperty(new StringParameterDefinition("NODE_LABEL", "")));
        project.getBuildersList().add(new ConditionalBuilder(new NodeLabelCondition("$${NODE_LABEL}"),
                new BuildStepRunner.Run(), Collections.singletonList(new MockBuilder(Result.UNSTABLE))));

        // $${NODE_LABEL} is the literal ${NODE_LABEL}, not the parameter, so the step is skipped
        FreeStyleBuild build = project.scheduleBuild2(0, new Cause.UserIdCause(),
                new ParametersAction(new StringParameterValue("NODE_LABEL", "linux"))).get();
        jenkinsRule.assertBuildStatus(Result.SUCCESS, build);
    }

    private boolean runs(FreeStyleBuild build, String expression) throws Exception {
        StreamBuildListener listener = new StreamBuildListener(System.out, StandardCharsets.UTF_8);
        return new NodeLabelCondition(expression).runPerform(build, listener);
    }
}
