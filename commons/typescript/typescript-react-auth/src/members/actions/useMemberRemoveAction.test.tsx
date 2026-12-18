import { renderHook } from "@testing-library/react";
import { TrashIcon } from "lucide-react";
import { describe, expect, it } from "vitest";
import { fakeMemberApi, mara, MemberTestProviders } from "../../../tests/vitest/memberFixtures";
import { useMemberRemoveAction } from "./useMemberRemoveAction";

describe("useMemberRemoveAction", () => {
  it("is a destructive action with the remove icon", () => {
    const { result } = renderHook(() => useMemberRemoveAction(fakeMemberApi(), mara), { wrapper: MemberTestProviders });

    expect(result.current.label).toBe("Remove");
    expect(result.current.variant).toBe("destructive");
    expect((result.current.icon as React.ReactElement).type).toBe(TrashIcon);
  });
});
