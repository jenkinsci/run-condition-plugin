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

import hudson.Extension;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.Item;
import hudson.model.Label;
import hudson.model.Node;
import hudson.util.FormValidation;
import jenkins.model.Jenkins;
import org.jenkins_ci.plugins.run_condition.Messages;
import org.jenkins_ci.plugins.run_condition.common.AlwaysPrebuildRunCondition;
import org.jenkinsci.plugins.tokenmacro.TokenMacro;
import org.kohsuke.stapler.AncestorInPath;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.QueryParameter;
import org.kohsuke.stapler.verb.POST;

/**
 * Runs if the node the build is executing on matches a label expression.
 */
public final class NodeLabelCondition extends AlwaysPrebuildRunCondition {

    private final String labelExpression;

    @DataBoundConstructor
    public NodeLabelCondition(String labelExpression) {
        this.labelExpression = labelExpression;
    }

    public String getLabelExpression() {
        return labelExpression;
    }

    @Override
    public boolean runPerform(final AbstractBuild<?, ?> build, final BuildListener listener) throws Exception {
        // build parameters and environment variables first, then token macros
        final String expression = TokenMacro.expandAll(build, listener,
                labelExpression == null ? null : build.getEnvironment(listener).expand(labelExpression));
        final Node node = build.getBuiltOn();
        final String nodeName = node == null ? "N/A" : node.getDisplayName();
        listener.getLogger().println(Messages.nodeLabelCondition_check(nodeName, expression));
        if (node == null || expression == null || expression.isBlank()) {
            return false;
        }
        final Label label;
        try {
            label = Label.parseExpression(expression);
        } catch (Exception e) {
            listener.error(Messages.nodeLabelCondition_invalid(expression, e.getMessage()));
            return false;
        }
        return label.matches(node);
    }

    @Extension
    public static class NodeLabelConditionDescriptor extends RunConditionDescriptor {

        @Override
        public String getDisplayName() {
            return Messages.nodeLabelCondition_displayName();
        }

        @POST
        public FormValidation doCheckLabelExpression(@AncestorInPath Item item, @QueryParameter String value) {
            if (item == null) {
                Jenkins.get().checkPermission(Jenkins.ADMINISTER);
            } else {
                item.checkPermission(Item.CONFIGURE);
            }
            if (value == null || value.isBlank()) {
                // a blank expression never matches, so the step would silently be skipped
                return FormValidation.error(Messages.nodeLabelCondition_blank());
            }
            if (value.contains("$")) {
                // contains variables that are only known at build time
                return FormValidation.ok();
            }
            try {
                Label.parseExpression(value);
                return FormValidation.ok();
            } catch (Exception e) {
                return FormValidation.error(e.getMessage());
            }
        }
    }
}
