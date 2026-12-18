import {
  createDataSliceControllerHooks,
  type DataSliceController,
  stringParam,
} from "@neckar-hub/typescript-react-utils/data-slice-filters";
import { MemberListResponseSortCriteria } from "@neckar-hub/typescript-utils/openapi-types";
import type { MemberListParams } from "./memberApi";

export type MemberDataSliceController = DataSliceController<MemberListParams, MemberListResponseSortCriteria>;

const memberDataSliceControllerHooks = createDataSliceControllerHooks<MemberListParams>(
  {
    freeText: stringParam(),
    roleLabel: stringParam(),
  },
  MemberListResponseSortCriteria,
);

export const useMemberDataSliceControllerFromUrl = memberDataSliceControllerHooks.useFromUrl;
export const useMemberDataSliceControllerFromState = memberDataSliceControllerHooks.useFromState;
