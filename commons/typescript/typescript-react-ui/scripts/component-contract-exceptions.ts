/**
 * Exported components without a root element of their own (a provider, a control component, a fragment of siblings), or whose
 * root element comes from a library that forwards no `data-slot`.
 *
 * Component name → reason. `component-contract.ts` reports an entry whose component no longer exists.
 */
export const COMPONENT_CONTRACT_EXCEPTIONS: ReadonlyMap<string, string> = new Map([
  ["ActionLockProvider", "context provider, renders only its children"],
  ["AddOnLeft", "fragment of the add-on and a separator inside the flex row of InputWrapper"],
  ["AddOnRight", "fragment of a separator and the add-on or clear button inside the flex row of InputWrapper"],
  ["ArchivedEditLockReason", "translated text in a fragment, no DOM element"],
  ["ArticleConditionsAccessoryFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["ArticleConditionsFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["ArticleConditionsInstallationTimeFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["BuildInfoValues", "fragment of dt/dd pairs inside the KeyValueGrid of the caller"],
  ["Delayed", "renders its children after a delay, no own DOM element"],
  ["DialogRegistry", "mounts the registered entity dialogs, no own DOM element"],
  ["EntityDialogMount", "renders the dialog of one atom or nothing, no own DOM element"],
  ["FormControl", "Radix Slot, merges id and aria props into its child, whose own data-slot stays"],
  ["FormField", "react-hook-form Controller with a context provider, renders only its render prop"],
  ["HighlightSource", "context provider, renders only its children"],
  ["InjectedImageDigest", "dt/dd pair as fragment inside the KeyValueGrid of the caller"],
  ["InjectedValue", "dt/dd pair as fragment inside the KeyValueGrid of the caller"],
  ["MultiStepControlProvider", "context provider, renders only its children"],
  ["PriceTimelineEntryFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["RenderIfValueDefined", "renders its render prop or NoValue, no own DOM element"],
  ["TaskUpsertFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["TimelineEntryTimingFormFields", "fragment of form fields placed one by one into the grid of the caller"],
  ["ToastProvider", "sonner Toaster renders its own section and forwards no data attribute"],
]);
