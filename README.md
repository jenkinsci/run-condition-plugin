# Run Condition plugin

Run Condition lets Jenkins plugins decide when to run a build step or a
post-build action. For example, you can skip a download when a file already
exists, or publish test results only when the workspace contains reports.

## Install

For Freestyle jobs, go to **Manage Jenkins > Plugins** and install [Conditional BuildStep](https://plugins.jenkins.io/conditional-buildstep/).
Jenkins installs Run Condition and its dependencies automatically.
For other installation options, see [Managing plugins](https://www.jenkins.io/doc/book/managing/plugins/).

## Using conditions in Freestyle jobs

1. Open the job's configuration. Under **Build Steps**, choose **Add build step**
   and select **Conditional step (single)**.
2. Under **Run?**, choose a condition and fill in its fields.
3. Under **Builder**, select the step to run when the condition is true.
   Save the job and run a build.

Use **Conditional steps (multiple)** to apply the same condition to a group
of steps. For post-build actions, use [Flexible Publish](https://plugins.jenkins.io/flexible-publish/).
[Build Keeper](https://plugins.jenkins.io/build-keeper-plugin/) uses conditions to
decide which builds to keep. [Run Condition Extras](https://plugins.jenkins.io/run-condition-extras/)
provides additional conditions.

## Features

| Condition | When the step runs |
| --- | --- |
| Always / Never | **Always** runs the step when Jenkins reaches it. Choose **Never** to disable the step and keep its configuration. |
| Boolean condition | The expanded value is `1`, `y`, `yes`, `t`, `true`, `on` or `run`, ignoring case. |
| Current build status | The result so far is within the selected range. |
| Previous completed build status | The last completed build of this job has the selected result. |
| Other job status | The latest build of another readable job has finished with the selected result. |
| File exists / Files match | A file exists or at least one file matches an include pattern and is not excluded. |
| Environment variable exists | The build environment contains the named variable. Enter `BUILD_NUMBER` in **Variable Name**. Jenkins expands `${BUILD_NUMBER}` to a number before looking it up. |
| Strings match / Numerical comparison | Two strings match or two numbers satisfy the selected comparison. |
| Regular expression match | The entire label matches the expression. Both fields support [Token Macro](https://plugins.jenkins.io/token-macro/). |
| Time / Day of week | The time falls within a range or the day is one of the selected days. |
| And / Or / Not | Combine conditions with **And** or **Or**. Use **Not** to reverse a condition. |
| Build Cause | A selected cause triggered the build. Examples include a timer, an SCM change, URLTrigger and GitHub Pull Request Builder. |
| Execution node | The build runs on one of the selected nodes. |
| Node label | The node running the build matches a Jenkins label expression. |
| Execute Shell / Execute Windows Batch commands | The command exits with status zero. |

## Examples

The screenshots show the **Run?** fields in a Freestyle job on Jenkins
2.580.3 with Conditional BuildStep 1.5.0.

### Run a step for a specific parameter value

Add a string parameter named `SOME_ENV`. Choose **Regular expression match**,
set **Expression** to `^MyEnvValue$` and set **Label** to
`${ENV,var="SOME_ENV"}`. The step runs when the parameter is `MyEnvValue`.

![Regular expression matching the value of SOME_ENV](docs/images/string-parameter.png)

### Run a step only on nodes with matching labels

Add a string parameter named `TARGET`. Under **Run?**, choose **Node label**
and set **Label Expression** to `${TARGET}`.

For example, on a node with the labels `windows` and `fast` but no `gpu` label,
`windows && fast` runs the step. Set `TARGET` to `windows && gpu` or leave it
empty to skip the step. The condition checks the node already running the
build. It does not move the build to another node.

### Run a step every fourth build starting with build 1

Choose **Regular expression match**. Set **Label** to `${BUILD_NUMBER}`
and **Expression** to the following pattern.

```text
[159]|[0-9]*(?:[02468][159]|[13579][37])
```

This matches builds 1, 5, 9, 13, 17 and so on. The pattern checks the last
one or two digits for a remainder of 1 when divided by 4. It uses the job's
build number, so failed builds count too.

### Run a step only when a file is missing

To skip a download when the archive is already present, choose **Not**
and nest **File exists** inside it. Set **File** to `dist/app.zip` and
**Base directory** to **Workspace**.

![Not wrapping a check for dist/app.zip in the workspace](docs/images/not-file-exists.png)

### Select deployment targets with a parameter

Add a string parameter named `PUBLISH_TO`. For each target, choose
**Regular expression match**. Use
`${ENV,var="PUBLISH_TO"}` as the **Expression** and the target name
as the **Label**. For example, the parameter value `^(UAT|DEMO)$` matches
the steps labeled `UAT` and `DEMO` and skips a step labeled `PRODUCTION`.

![The PUBLISH_TO parameter supplies the regular expression for the UAT target](docs/images/param-publish.png)

### Publish JUnit reports only when files match

With Flexible Publish, add a conditional action for the JUnit publisher.
Choose **Files match**, set **Includes** to `target/**/TEST-*.xml` and
choose **Workspace** as the base directory. Use the same pattern for
the publisher's test reports.

![Files match checks the workspace for JUnit report files](docs/images/pub-junit.png)

### Limit a step to working hours

Choose **And** and add **Time** and **Day of week**. The example runs
from 09:00 through 18:30 on weekdays. Leave **Use build time** unchecked
to evaluate the time when Jenkins reaches the step.

![Time from 09:00 to 18:30 combined with Weekdays](docs/images/work-hours.png)

A time range can cross midnight. For example, 22:00 through 06:00 matches
23:00 and 05:00.

### Detect a change from success to failure

Choose **And**. Set **Previous completed build status** to **Success** and set
both limits of **Current build status** to **Failed**. Jenkins skips earlier
builds still in progress when looking for a previous result. With no
completed build, the previous status condition is false.

![Previous success and current failure combined with And](docs/images/status-change.png)

### Check the latest result of another job

Choose **Other job status**, enter the full job name, such as `team/develop`,
and select the required result. If the latest build is still running,
Jenkins skips the step even if an earlier build succeeded.

![Other job status configured to require a successful build of team/develop](docs/images/other-job.png)

The build needs read access to the other job. Builds running as SYSTEM
can check only publicly readable jobs. A missing or unreadable job, the
current job, or a job with no builds also causes the step to be skipped.

## Troubleshooting

### Why did Jenkins skip a step set to Always?

**Always** runs a step when Jenkins reaches it. If an earlier build step
returns false, Jenkins stops running build steps, so it never evaluates
the next condition. For work that needs to run after a failure, use a
post-build action that supports that result.

### Why is a step missing from Add step to condition?

The [Conditional BuildStep plugin](https://plugins.jenkins.io/conditional-buildstep/)
provides this menu. Its default list checks which builders apply to the job.
Check whether you can add the step directly to the same job. The plugin
that provides it may also require a permission.

For example, [Scriptler](https://plugins.jenkins.io/scriptler/) checks
whether you can run scripts before it offers **Scriptler Script**.
Permission to configure the job alone does not make the step available.

## How to contribute a RunCondition to the Run Condition Plugin

Plugins can implement the [RunCondition extension point](src/main/java/org/jenkins_ci/plugins/run_condition/RunCondition.java).
For a working example in this repository, see **Previous completed build status**.

* [PreviousBuildStatusCondition.java](src/main/java/org/jenkins_ci/plugins/run_condition/core/PreviousBuildStatusCondition.java)
  defines the condition, checks the result and registers its descriptor.
* [config.jelly](src/main/resources/org/jenkins_ci/plugins/run_condition/core/PreviousBuildStatusCondition/config.jelly)
  provides the result selector.
* [help.html](src/main/resources/org/jenkins_ci/plugins/run_condition/core/PreviousBuildStatusCondition/help.html)
  explains the condition in the job configuration.
* [PreviousBuildStatusConditionTest.java](src/test/java/org/jenkins_ci/plugins/run_condition/core/PreviousBuildStatusConditionTest.java)
  covers configuration and build behavior.

![Help for Previous completed build status in a Freestyle job](docs/images/condition-help.png)

For a separate plugin example, see the [Run Condition example plugin](https://github.com/bap2000/jenkins-run-condition-example-plugin).

## Changelog

For recent versions, see [GitHub Releases](https://github.com/jenkinsci/run-condition-plugin/releases).
For versions 1.0 and older, see the [old changelog](https://github.com/jenkinsci/run-condition-plugin/blob/276.v97298f3a_cd51/CHANGELOG-old.md).
