/*
 * The MIT License
 *
 * Copyright (C) 2011 by Anthony Robinson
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
import hudson.model.Result;
import hudson.util.ListBoxModel;
import jenkins.model.Jenkins;
import org.jenkins_ci.plugins.run_condition.Messages;
import org.jenkins_ci.plugins.run_condition.common.AlwaysPrebuildRunCondition;
import org.kohsuke.stapler.AncestorInPath;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.verb.POST;

public final class PreviousBuildStatusCondition extends AlwaysPrebuildRunCondition {

    private final Result result;

    @DataBoundConstructor
    public PreviousBuildStatusCondition(String result) {
        this.result = StatusCondition.resultFormString(result);
    }

    public String getResult() {
        return result.toString();
    }

    @Override
    public boolean runPerform(AbstractBuild<?, ?> build, BuildListener listener) {
        AbstractBuild<?, ?> previous = build.getPreviousCompletedBuild();
        if (previous == null) {
            listener.getLogger().println(Messages.previousBuildStatusCondition_missing());
            return false;
        }
        Result actual = previous.getResult();
        listener.getLogger().println(Messages.previousBuildStatusCondition_check(actual, result));
        return result.equals(actual);
    }

    @Extension
    public static class DescriptorImpl extends RunConditionDescriptor {
        @Override
        public String getDisplayName() {
            return Messages.previousBuildStatusCondition_displayName();
        }

        @POST
        public ListBoxModel doFillResultItems(@AncestorInPath Item item) {
            if (item == null) {
                Jenkins.get().checkPermission(Jenkins.ADMINISTER);
            } else {
                item.checkPermission(Item.CONFIGURE);
            }
            return StatusCondition.StatusConditionDescriptor.getResultsModel();
        }
    }
}
