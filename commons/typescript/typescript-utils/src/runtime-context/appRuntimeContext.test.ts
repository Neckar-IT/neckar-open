/**
 * @vitest-environment jsdom
 *
 * The package tests in a node environment; the runtime context is read from `<meta>` tags.
 */

/**
 * Imports
 */

import { afterEach, describe, expect, it } from "vitest";
import { DeploymentStage, ExecutionEnvironment } from "../openapi-types";
import { injectMeta } from "../serve-time-injection/serveTimeInjectionTestSupport";
import { appRuntimeContext } from "./appRuntimeContext";
import { RuntimeContextMetaNames } from "./runtimeContextMeta";

/**
 * Helpers
 */

afterEach(() => {
  document.head.replaceChildren();
});

/**
 * Tests
 */

describe("appRuntimeContext", () => {
  it("reads all three axes the deployment injected", () => {
    injectMeta(RuntimeContextMetaNames.executionEnvironment, ExecutionEnvironment.Docker);
    injectMeta(RuntimeContextMetaNames.deploymentStage, DeploymentStage.Demo);
    injectMeta(RuntimeContextMetaNames.serviceHost, "demo.app.turboangebot.de");

    expect(appRuntimeContext()).toEqual({
      executionEnvironment: ExecutionEnvironment.Docker,
      deploymentStage: DeploymentStage.Demo,
      serviceHost: "demo.app.turboangebot.de",
    });
  });

  //Vitest reports import.meta.env.DEV === true, so the stage takes the development-machine branch.
  it("reports the development-machine defaults when nothing was injected at all", () => {
    expect(appRuntimeContext()).toEqual({
      executionEnvironment: undefined,
      deploymentStage: DeploymentStage.Development,
      serviceHost: undefined,
    });
  });
});
