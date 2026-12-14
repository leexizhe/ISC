import { useState } from 'react'
import {
  Alert,
  Autocomplete,
  Button,
  Card,
  Divider,
  Grid,
  Group,
  SegmentedControl,
  Select,
  Stack,
  Text,
  TextInput,
  Textarea,
  Title,
} from '@mantine/core'
import { DateInput } from '@mantine/dates'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { IconCircleCheck, IconSearch } from '@tabler/icons-react'
import dayjs from 'dayjs'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { notifications } from '@mantine/notifications'
import { Link } from 'react-router-dom'
import { z } from 'zod'
import { api, ApiError } from '../api/client'
import { courseOptions, useCourses } from '../api/queries'
import type { Participant, Registration } from '../api/types'
import { isValidFin, isValidNric } from '../lib/singaporeId'
import { fmtDays, fmtMoney, fmtValidity, notifyError } from '../lib/format'
import { uploadParticipantPhoto } from '../lib/passportPhoto'
import { type CroppedPhoto, PhotoPicker } from '../components/ParticipantPhoto'

const NATIONALITIES = [
  'Bangladesh',
  'China',
  'Croatia',
  'India',
  'Indonesia',
  'Malaysia',
  'Myanmar',
  'Norway',
  'Pakistan',
  'Philippines',
  'Russia',
  'South Korea',
  'Sri Lanka',
  'Thailand',
  'Ukraine',
  'United Kingdom',
  'Vietnam',
]

const COC_GRADES = [
  'Class 1 Deck (Master)',
  'Class 2 Deck (Chief Mate)',
  'Class 3 Deck (Officer of the Watch)',
  'Class 4 Deck',
  'Class 5 Deck',
  'Port Limit Special Grade',
  'Harbour Craft Master (Port Limit)',
  'Foreign CoC (endorsed by MPA)',
]

const schema = z
  .object({
    residency: z.enum(['LOCAL', 'FOREIGNER']),
    fullName: z.string().trim().min(2, 'Full name is required'),
    dateOfBirth: z.iso.date({ error: 'Date of birth is required' }),
    email: z.string().trim().email('Enter a valid email'),
    mobile: z
      .string()
      .trim()
      .regex(/^\+?[0-9 ()-]{8,20}$/, 'Enter a valid phone number'),
    company: z.string().optional(),
    cocGrade: z.string().optional(),
    cocNumber: z.string().optional(),
    nric: z.string().optional(),
    citizenship: z.enum(['SINGAPORE_CITIZEN', 'PERMANENT_RESIDENT']).nullable().optional(),
    passportNo: z.string().optional(),
    nationality: z.string().nullable().optional(),
    passportExpiry: z.iso.date().nullable().optional(),
    fin: z.string().optional(),
    courseId: z.string({ error: 'Select a course' }).min(1, 'Select a course'),
    remarks: z.string().max(500).optional(),
  })
  .superRefine((v, ctx) => {
    const issue = (path: string, message: string) => ctx.addIssue({ code: 'custom', path: [path], message })
    if (dayjs().diff(v.dateOfBirth, 'year') < 16) issue('dateOfBirth', 'Participant must be at least 16 years old')
    if (v.residency === 'LOCAL') {
      if (!v.nric || !isValidNric(v.nric)) issue('nric', 'Enter a valid NRIC (e.g. S1234567D)')
      if (!v.citizenship) issue('citizenship', 'Select Singapore Citizen or PR')
    } else {
      if (!v.passportNo || !/^[A-Za-z0-9]{5,20}$/.test(v.passportNo.trim()))
        issue('passportNo', 'Enter a valid passport number')
      if (!v.nationality) issue('nationality', 'Nationality is required')
      if (!v.passportExpiry) issue('passportExpiry', 'Passport expiry is required')
      else if (!dayjs(v.passportExpiry).isAfter(dayjs(), 'day')) issue('passportExpiry', 'Passport has expired')
      if (v.fin && !isValidFin(v.fin)) issue('fin', 'Enter a valid FIN or leave blank')
    }
  })

type FormValues = z.infer<typeof schema>

const EMPTY: FormValues = {
  residency: 'LOCAL',
  fullName: '',
  dateOfBirth: '',
  email: '',
  mobile: '',
  company: '',
  cocGrade: '',
  cocNumber: '',
  nric: '',
  citizenship: null,
  passportNo: '',
  nationality: null,
  passportExpiry: null,
  fin: '',
  courseId: '',
  remarks: '',
}

const titleCase = (s: string | null | undefined) =>
  s ? s.toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase()) : null

export function RegisterPage() {
  const { data: courses } = useCourses()
  const [lookupId, setLookupId] = useState('')
  const [lookupMsg, setLookupMsg] = useState<string | null>(null)
  // Cropped photo waiting for the registration to be saved.
  const [photo, setPhoto] = useState<CroppedPhoto | null>(null)

  const { control, register, handleSubmit, reset, setError, formState } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: EMPTY,
  })
  const residency = useWatch({ control, name: 'residency' })
  const courseId = useWatch({ control, name: 'courseId' })
  const course = courses?.find((c) => String(c.id) === courseId)
  const err = (k: keyof FormValues) => formState.errors[k]?.message as string | undefined

  const lookup = useMutation({
    // 404 PARTICIPANT_NOT_FOUND just means a first-time participant.
    mutationFn: (id: string) =>
      api<Participant>(`/participants/lookup?idNumber=${encodeURIComponent(id)}`).catch((e: unknown) => {
        if (e instanceof ApiError && e.errorCode === 'PARTICIPANT_NOT_FOUND') return undefined
        throw e
      }),
    onSuccess: (p) => {
      if (!p) {
        setLookupMsg('No existing record — please fill in the particulars for a new participant.')
        const v = lookupId.trim().toUpperCase()
        reset({
          ...EMPTY,
          ...(isValidNric(v) ? { residency: 'LOCAL', nric: v } : { residency: 'FOREIGNER', passportNo: v }),
        })
        return
      }
      setLookupMsg(`Returning participant found: ${p.fullName}. Please verify the particulars below.`)
      reset({
        ...EMPTY,
        residency: p.residency,
        fullName: p.fullName,
        dateOfBirth: p.dateOfBirth,
        email: p.email,
        mobile: p.mobile,
        company: p.company ?? '',
        cocGrade: p.cocGrade ?? '',
        cocNumber: p.cocNumber ?? '',
        nric: p.nric ?? '',
        citizenship: p.citizenship ?? null,
        passportNo: p.passportNo ?? '',
        nationality: p.residency === 'FOREIGNER' ? titleCase(p.nationality) : null,
        passportExpiry: p.passportExpiry ?? null,
        fin: p.fin ?? '',
      })
    },
    onError: notifyError,
  })

  const clearForm = () => {
    reset(EMPTY)
    if (photo) URL.revokeObjectURL(photo.url)
    setPhoto(null)
    lookup.reset()
  }

  const submit = useMutation({
    mutationFn: async (v: FormValues) => {
      const registration = await api<Registration>('/registrations', {
        method: 'POST',
        json: {
          courseId: Number(v.courseId),
          remarks: v.remarks,
          participant: {
            residency: v.residency,
            fullName: v.fullName,
            dateOfBirth: v.dateOfBirth,
            email: v.email,
            mobile: v.mobile,
            company: v.company,
            cocGrade: v.cocGrade,
            cocNumber: v.cocNumber,
            ...(v.residency === 'LOCAL'
              ? {
                  nric: v.nric?.trim().toUpperCase(),
                  citizenship: v.citizenship,
                }
              : {
                  passportNo: v.passportNo?.trim().toUpperCase(),
                  nationality: v.nationality,
                  passportExpiry: v.passportExpiry ?? undefined,
                  fin: v.fin?.trim().toUpperCase() || undefined,
                }),
          },
        },
      })
      // The registration is already saved; a failed photo upload must not hide that, so it only warns.
      if (photo) {
        await uploadParticipantPhoto(registration.participantId, photo.blob).catch((e: unknown) =>
          notifications.show({
            color: 'orange',
            title: 'Registered, but the photo was not saved',
            message: `${e instanceof Error ? e.message : String(e)} Add it from the participant's page.`,
          }),
        )
      }
      return registration
    },
    onSuccess: () => {
      setLookupMsg(null)
      setLookupId('')
      clearForm()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    onError: (e) => {
      if (e instanceof ApiError && Object.keys(e.fieldErrors).length) {
        for (const [field, message] of Object.entries(e.fieldErrors)) {
          setError(field.replace(/^participant\./, '') as keyof FormValues, {
            message,
          })
        }
      }
      notifyError(e)
    },
  })
  const registered = submit.data

  return (
    <Stack maw={980}>
      <Title order={2}>New Registration</Title>

      {registered && (
        <Alert
          color="teal"
          icon={<IconCircleCheck />}
          title="Registration recorded"
          withCloseButton
          onClose={() => submit.reset()}
        >
          <b>{registered.participantName}</b> is now pending for <b>{registered.courseCode}</b>
          {registered.attemptNo > 1 ? ` (attempt ${registered.attemptNo})` : ''}.{' '}
          <Link to={`/pending?courseId=${registered.courseId}`}>View pending list</Link>
        </Alert>
      )}

      <Card withBorder>
        <Text fw={600} mb="xs">
          Returning participant? Look up by NRIC or passport number
        </Text>
        <Group align="flex-end">
          <TextInput
            placeholder="e.g. S1234567D or E1234567"
            value={lookupId}
            onChange={(e) => setLookupId(e.currentTarget.value)}
            onKeyDown={(e) => e.key === 'Enter' && lookupId.trim() && lookup.mutate(lookupId)}
            style={{ flex: 1 }}
          />
          <Button
            leftSection={<IconSearch size={16} />}
            variant="light"
            loading={lookup.isPending}
            disabled={!lookupId.trim()}
            onClick={() => lookup.mutate(lookupId)}
          >
            Look up
          </Button>
        </Group>
        {lookupMsg && (
          <Text size="sm" c="dimmed" mt="xs">
            {lookupMsg}
          </Text>
        )}
      </Card>

      <form onSubmit={handleSubmit((v) => submit.mutate(v))} noValidate>
        <Card withBorder>
          <Stack>
            <Controller
              control={control}
              name="residency"
              render={({ field }) => (
                <SegmentedControl
                  {...field}
                  data={[
                    { value: 'LOCAL', label: 'Local (Citizen / PR)' },
                    { value: 'FOREIGNER', label: 'Foreigner' },
                  ]}
                />
              )}
            />

            <Divider label="Identity document" labelPosition="left" />
            {residency === 'LOCAL' ? (
              <Grid>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <TextInput
                    label="NRIC"
                    placeholder="S1234567D"
                    withAsterisk
                    error={err('nric')}
                    {...register('nric')}
                  />
                </Grid.Col>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <Controller
                    control={control}
                    name="citizenship"
                    render={({ field }) => (
                      <Select
                        label="Citizenship"
                        withAsterisk
                        data={[
                          {
                            value: 'SINGAPORE_CITIZEN',
                            label: 'Singapore Citizen',
                          },
                          {
                            value: 'PERMANENT_RESIDENT',
                            label: 'Singapore PR',
                          },
                        ]}
                        value={field.value || null}
                        onChange={field.onChange}
                        error={err('citizenship')}
                      />
                    )}
                  />
                </Grid.Col>
              </Grid>
            ) : (
              <Grid>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <TextInput
                    label="Passport number"
                    withAsterisk
                    error={err('passportNo')}
                    {...register('passportNo')}
                  />
                </Grid.Col>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <Controller
                    control={control}
                    name="nationality"
                    render={({ field }) => (
                      <Autocomplete
                        label="Nationality"
                        withAsterisk
                        data={NATIONALITIES}
                        value={field.value ?? ''}
                        onChange={field.onChange}
                        error={err('nationality')}
                      />
                    )}
                  />
                </Grid.Col>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <Controller
                    control={control}
                    name="passportExpiry"
                    render={({ field }) => (
                      <DateInput
                        label="Passport expiry"
                        withAsterisk
                        valueFormat="D MMM YYYY"
                        minDate={new Date()}
                        value={field.value || null}
                        onChange={field.onChange}
                        error={err('passportExpiry')}
                      />
                    )}
                  />
                </Grid.Col>
                <Grid.Col span={{ base: 12, sm: 6 }}>
                  <TextInput
                    label="FIN (if holding a Singapore work pass)"
                    placeholder="F1234567N"
                    error={err('fin')}
                    {...register('fin')}
                  />
                </Grid.Col>
              </Grid>
            )}

            <Divider label="Particulars" labelPosition="left" />
            <Grid>
              <Grid.Col span={{ base: 12, sm: 8 }}>
                <TextInput
                  label="Full name (as in ID)"
                  withAsterisk
                  error={err('fullName')}
                  {...register('fullName')}
                />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 4 }}>
                <Controller
                  control={control}
                  name="dateOfBirth"
                  render={({ field }) => (
                    <DateInput
                      label="Date of birth"
                      withAsterisk
                      valueFormat="D MMM YYYY"
                      maxDate={new Date()}
                      defaultLevel="decade"
                      value={field.value || null}
                      onChange={field.onChange}
                      error={err('dateOfBirth')}
                    />
                  )}
                />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 6 }}>
                <TextInput label="Email" type="email" withAsterisk error={err('email')} {...register('email')} />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 6 }}>
                <TextInput
                  label="Mobile"
                  placeholder="+65 9123 4567"
                  withAsterisk
                  error={err('mobile')}
                  {...register('mobile')}
                />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 6 }}>
                <TextInput label="Company / employer" {...register('company')} />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 3 }}>
                <Controller
                  control={control}
                  name="cocGrade"
                  render={({ field }) => (
                    <Autocomplete
                      label="CoC grade"
                      data={COC_GRADES}
                      value={field.value ?? ''}
                      onChange={field.onChange}
                    />
                  )}
                />
              </Grid.Col>
              <Grid.Col span={{ base: 12, sm: 3 }}>
                <TextInput label="CoC number" {...register('cocNumber')} />
              </Grid.Col>
            </Grid>

            <Divider label="Photo" labelPosition="left" />
            <PhotoPicker value={photo} onChange={setPhoto} savedUrl={lookup.data?.photoUrl ?? null} />

            <Divider label="Course / assessment" labelPosition="left" />
            <Controller
              control={control}
              name="courseId"
              render={({ field }) => (
                <Select
                  label="Course"
                  withAsterisk
                  searchable
                  placeholder="Select the course to register for"
                  data={courseOptions(courses)}
                  value={field.value || null}
                  onChange={(v) => field.onChange(v ?? '')}
                  error={err('courseId')}
                />
              )}
            />
            {course && (
              <Card bg="gray.0" p="sm">
                <Group gap="xl">
                  <Text size="sm">
                    <b>Duration:</b> {fmtDays(course.durationDays)}
                  </Text>
                  <Text size="sm">
                    <b>Fee:</b> {fmtMoney(course.feeSgd)}
                  </Text>
                  <Text size="sm">
                    <b>Certificate validity:</b> {fmtValidity(course.certValidityYears)}
                  </Text>
                </Group>
                {course.targetAudience && (
                  <Text size="sm" c="dimmed" mt={4}>
                    For: {course.targetAudience}
                  </Text>
                )}
              </Card>
            )}
            <Textarea label="Remarks" autosize minRows={2} {...register('remarks')} />

            <Group justify="flex-end">
              <Button variant="default" onClick={clearForm}>
                Clear
              </Button>
              <Button type="submit" loading={submit.isPending}>
                Register
              </Button>
            </Group>
          </Stack>
        </Card>
      </form>
    </Stack>
  )
}
