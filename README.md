# Run condition plugin

## Features

This plugin defines an ExtensionPoint that can be used by plugins to
define new Run Conditions and to use Run Conditions to decide whether to
run a build step.

This plugin defines a few core Run Conditions:

-   **Always / Never**  
    The always and Never conditions can be used to disable a build step
    from the job configuration without losing the current configuration
    for that build step
-   **Boolean condition**  
    Run the step if a token expands to a representation of true (or the
    string "run")
-   **Current status**  
    Run the build step if the current build status is within the
    configured range
-   **Previous completed build status**\
    Run a step if the previous completed build of this job had the selected
    result. Builds still running are skipped. With no completed build, the
    condition is false.
    To detect a change from success to failure, combine this condition set
    to success with **Current build status** set to failure for both limits
    using **And**.
-   **Other job status**\
    Run a step only if another job's latest build has finished with the
    selected result. Enter the full job name, for example `team/develop`.
    A missing job, an unreadable job, a job with no builds or a build still
    running will skip the step. The build needs read access to the job.
    Builds running as SYSTEM can only check publicly readable jobs.
-   **File exists / Files match**  
    Run the step if a file exists, or at least one file matches a
    pattern.
-   **Environment variable exists**\
    Run the step only when the build environment contains the named variable.
    In **Variable Name**, enter the name alone, such as `BUILD_NUMBER`.
    Jenkins expands `${BUILD_NUMBER}` to a number before checking for the variable.
-   **Strings match**  
    Run if the two strings are the same
-   **Numerical comparison**  
    Run the build step depending on the result of comparing two numbers.
    Very useful with tokens
    provided by the "Static Code Analysis
    Plug-ins" that were integrated into the [Warnings Next Generation](https://plugins.jenkins.io/warnings-ng)
-   **Regular expression match**  
    Provide a regular expression and a label. The build step will run if
    the expression matches the label. Both the expression and the label
    are expanded with the [Token Macro
    Plugin](https://plugins.jenkins.io/token-macro/)
    enabling a dynamic (parameterized) regex, label or both.
-   **Time / Day of week**  
    Only run during a specified period of the day, or day of the week.
-   **And / Or / Not**  
    Logical operations to enable the combining and sense inversion of
    Run Conditions
-   **Build Cause**  
    Run the build step depending on the cause of the build e.g.
    triggered by timer, user, scm-change,...
-   **Script Condition**  
    Use shell script to decide whether a step should be skipped
-   **Windows Batch Condition**  
    Use windows batch to decide whether a step should be skipped 

#### Run Conditions are currently used in the following plugins

-   [Build Keeper
    Plugin](https://plugins.jenkins.io/build-keeper-plugin/)
    —
    Select a policy for automatically marking builds as "keep forever"
    to enable long term analysis trending when discarding old builds -
    or use to protect logs and artifacts from certain builds
-   [Conditional BuildStep
    Plugin](https://plugins.jenkins.io/conditional-buildstep/)
    — A buildstep wrapping any number of other buildsteps, controlling
    their execution based on a defined condition.
-   [Run Condition Extras
    Plugin](https://plugins.jenkins.io/run-condition-extras/)
    —
    This plugin provides additional run conditions and integrations for
    [Run Condition
    Plugin](https://plugins.jenkins.io/run-condition/)

## Install

This plugin is used by other plugins and will be installed automatically
when one of those is installed from the Update Center.

To install manually, download the latest plugin from
<http://mirrors.jenkins-ci.org/plugins/run-condition/> and use the
Upload Plugin option in the Advanced tab of the Plugin Manager.  
If you do install manually, you will need to also install the [Token
Macro
Plugin](https://plugins.jenkins.io/token-macro/)
from <http://mirrors.jenkins-ci.org/plugins/token-macro/>.

## Using conditions in Freestyle jobs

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

## Examples

#### Example: Control execution by a string parameter

... this one gets executed if 'SOME\_ENV' (any environment variable)
matches the string 'MyEnvValue'. As any build parameter gets exposed as
an environment variable, the value can be controlled by a parameter.

![Control execution by a string parameter](docs/images/screen-capture-3.jpg)

#### Run a step every fourth build starting with build 1

Choose **Regular expression match**. Set **Label** to `${BUILD_NUMBER}`
and **Expression** to the following pattern.

```text
[159]|[0-9]*(?:[02468][159]|[13579][37])
```

This matches builds 1, 5, 9, 13, 17 and so on. The pattern checks the last
one or two digits for a remainder of 1 when divided by 4. It uses the job's
build number, so failed builds count too.

#### Example: Run a build step if a file **does not** exist

Use the logical **Not** condition, and inside, select **File exists**

![Run a build step if a file does not exist](docs/images/not-file-exists.png)

#### Example: Use a parameterised build to select which publishers to run

I.e. Set string parameter on a parameterized build to ^(UAT\|DEMO)$ to
run all steps that are labeled with either DEMO or UAT

![Use a parameterised build to select which publishers to run](docs/images/param-publish.png)

#### Example: Only publish junit reports if we have some result files

![Only publish junit reports if we have some result files](docs/images/pub-junit.png)

#### Example: Only sound the sirens during work hours

Add an **And** condition and then add **Time** and **Day of week**
conditions to it

![Only sound the sirens during work hours](docs/images/work-hours.png)

## How to contribute a RunCondition to the Run Condition Plugin

This plugin provides an ExtensionPoint which enables other plugins to
provide new Run Conditions to plugins that use them.  
There is an [example plugin](https://github.com/bap2000/jenkins-run-condition-example-plugin) on GitHub.
![run-cond-eg-help](docs/images/run-cond-eg-help.png)  
[This](src/main/java/org/jenkins_ci/plugins/run_condition/RunCondition.java) is the RunCondition ExtensionPoint.  
[This one file](https://github.com/bap2000/jenkins-run-condition-example-plugin/blob/master/src/main/java/org/jenkins_ci/plugins/run_condition/example/ExampleCondition.java) contains **all** of the java code in the Example plugin.  
And [this](https://github.com/bap2000/jenkins-run-condition-example-plugin/blob/master/src/main/resources/org/jenkins_ci/plugins/run_condition/example/ExampleCondition/config.jelly) is the XML for the view

## Changelog
For recent versions, see [GitHub Releases](https://github.com/jenkinsci/run-condition-plugin/releases)  
For versions 1.0 and older, see the [old CHANGELOG](https://github.com/jenkinsci/run-condition-plugin/blob/276.v97298f3a_cd51/CHANGELOG-old.md)
