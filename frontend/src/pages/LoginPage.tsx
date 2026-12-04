import { useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Center,
  Paper,
  PasswordInput,
  Stack,
  Text,
  TextInput,
  ThemeIcon,
  Title,
} from '@mantine/core'
import { IconAnchor } from '@tabler/icons-react'
import { useForm } from 'react-hook-form'
import { useAuth } from '../auth/AuthContext'

interface LoginForm {
  username: string
  password: string
}

export function LoginPage() {
  const { login } = useAuth()
  const [error, setError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<LoginForm>({
    defaultValues: { username: '', password: '' },
  })

  const onSubmit = handleSubmit(async ({ username, password }) => {
    setError(null)
    try {
      await login(username, password)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Login failed')
    }
  })

  return (
    <Box mih="100vh" bg="linear-gradient(160deg, #0b2a4a 0%, #134a7c 60%, #1d6aa8 100%)">
      <Center mih="100vh" p="md">
        <Paper w={380} maw="100%" p="xl" shadow="xl">
          <form onSubmit={onSubmit}>
            <Stack>
              <Stack gap={4} align="center">
                <ThemeIcon size={52} radius="xl" color="navy.9">
                  <IconAnchor size={30} />
                </ThemeIcon>
                <Title order={3} ta="center">
                  Integrated Simulation Centre
                </Title>
                <Text c="dimmed" size="sm">
                  Registration Counter
                </Text>
              </Stack>
              {error && (
                <Alert color="red" variant="light">
                  {error}
                </Alert>
              )}
              <TextInput
                label="Username"
                autoComplete="username"
                autoFocus
                {...register('username', { required: true })}
              />
              <PasswordInput
                label="Password"
                autoComplete="current-password"
                {...register('password', { required: true })}
              />
              <Button type="submit" loading={formState.isSubmitting} fullWidth>
                Log in
              </Button>
            </Stack>
          </form>
        </Paper>
      </Center>
    </Box>
  )
}
