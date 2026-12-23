package org.jenkins_ci.plugins.run_condition.core;

import hudson.Extension;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.Item;
import hudson.model.Job;
import hudson.model.Result;
import hudson.security.ACL;
import hudson.util.ListBoxModel;
import jenkins.model.Jenkins;
import org.jenkins_ci.plugins.run_condition.Messages;
import org.jenkins_ci.plugins.run_condition.common.AlwaysPrebuildRunCondition;
import org.kohsuke.stapler.AncestorInPath;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.verb.POST;
import org.springframework.security.access.AccessDeniedException;

public final class OtherJobStatusCondition extends AlwaysPrebuildRunCondition {
    private final String jobName;
    private final Result result;

    @DataBoundConstructor
    public OtherJobStatusCondition(String jobName, String result) {
        this.jobName = jobName;
        this.result = StatusCondition.resultFormString(result);
    }

    public String getJobName() {
        return jobName;
    }

    public String getResult() {
        return result.toString();
    }

    @Override
    public boolean runPerform(AbstractBuild<?, ?> build, BuildListener listener) {
        if (jobName == null || jobName.isBlank()) {
            return false;
        }
        var auth = Jenkins.getAuthentication2();
        // Do not let a SYSTEM build reveal the status of a private job.
        try (var ignored = ACL.as2(ACL.SYSTEM2.equals(auth) ? Jenkins.ANONYMOUS2 : auth)) {
            Jenkins jenkins = Jenkins.get();
            if (!jenkins.hasPermission(Jenkins.READ)) {
                return false;
            }
            Job<?, ?> job = jenkins.getItemByFullName(jobName, Job.class);
            if (job == null || job == build.getProject() || !job.hasPermission(Item.READ)) {
                return false;
            }
            var latest = job.getLastBuild();
            return latest != null && !latest.isBuilding() && result.equals(latest.getResult());
        } catch (AccessDeniedException e) {
            return false;
        }
    }

    @Extension
    public static class DescriptorImpl extends RunConditionDescriptor {
        @Override
        public String getDisplayName() {
            return Messages.otherJobStatusCondition_displayName();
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
